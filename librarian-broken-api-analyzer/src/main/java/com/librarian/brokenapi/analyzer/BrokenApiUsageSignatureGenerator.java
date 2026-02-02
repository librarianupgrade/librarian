package com.librarian.brokenapi.analyzer;

import cn.hutool.core.io.file.FileReader;
import com.librarian.brokenapi.analyzer.visitor.PresentErrorVisitor;
import com.librarian.common.util.JDTUtil;
import org.eclipse.jdt.core.dom.ASTNode;
import org.eclipse.jdt.core.dom.AbstractTypeDeclaration;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.MethodDeclaration;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.IDocument;

import java.io.File;

public class BrokenApiUsageSignatureGenerator {

    private final static Integer FINGERPRINT_CONTEXT_SIZE = 2;

    public static String generateFingerprint(BrokenApiUsage brokenApiUsage) throws BadLocationException {
        Integer errorLineNumber = brokenApiUsage.getBrokenApi().getErrorLineNumber();
        File codeFile = brokenApiUsage.getBrokenApi().getCodeFile();
        String sourceCode = new FileReader(codeFile).readString();
        IDocument doc = new Document(sourceCode);

        int maxLine = doc.getNumberOfLines();

        int fingerprintStartLine = Math.max(errorLineNumber - FINGERPRINT_CONTEXT_SIZE, 1);
        int fingerprintEndLine = Math.min(errorLineNumber + FINGERPRINT_CONTEXT_SIZE, maxLine);

        int startOffset = doc.getLineOffset(fingerprintStartLine - 1);
        int endOffset = doc.getLineOffset(fingerprintEndLine - 1) + doc.getLineLength(fingerprintEndLine - 1);
        String snippet = sourceCode.substring(startOffset, endOffset);
        return snippet.replaceAll("\\s+", "");
    }

    /**
     * The rule for extracting the API name is as follows:
     * First, check if the error occurs within a method declaration. If it does, find the parent method declaration or the parent type declaration that contains this method declaration.
     * If the error does not occur within a method declaration, directly find the parent type declaration that contains the error line.
     *
     * @param brokenApiUsage The broken API usage
     * @return The extracted API name
     */
    public static String generateApiNameErrorPresent(BrokenApiUsage brokenApiUsage) {
        BrokenApi brokenApi = brokenApiUsage.getBrokenApi();
        File codeFile = brokenApi.getCodeFile();
        Integer errorLineNumber = brokenApi.getErrorLineNumber();

        CompilationUnit compilationUnit = JDTUtil.parseCode(codeFile);
        PresentErrorVisitor presentErrorVisitor = new PresentErrorVisitor(errorLineNumber, compilationUnit);
        compilationUnit.accept(presentErrorVisitor);

        MethodDeclaration targetMethodDeclaration = presentErrorVisitor.getTargetMethodDeclaration();
        AbstractTypeDeclaration targetTypeDeclaration = presentErrorVisitor.getTargetTypeDeclaration();
        if (targetMethodDeclaration != null) {
            ASTNode p = targetMethodDeclaration;
            while (p != null) {
                p = p.getParent();
                if (p instanceof MethodDeclaration methodDeclaration) {
                    return methodDeclaration.getName().getIdentifier();
                } else if (p instanceof AbstractTypeDeclaration parentTypeDeclaration) {
                    return parentTypeDeclaration.getName().getIdentifier();
                }
            }
        } else if (targetTypeDeclaration != null) {
            return targetTypeDeclaration.getName().getIdentifier();
        }
        return null;
    }
}

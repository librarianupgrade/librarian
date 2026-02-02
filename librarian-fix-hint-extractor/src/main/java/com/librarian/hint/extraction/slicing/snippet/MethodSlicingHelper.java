package com.librarian.hint.extraction.slicing.snippet;

import com.librarian.common.util.ClassUtil;
import com.librarian.common.util.JDTUtil;
import com.librarian.hint.extraction.slicing.MethodTrimmer;
import com.librarian.hint.extraction.slicing.snippet.visitor.MethodLineVisitor;
import com.librarian.hint.extraction.slicing.snippet.visitor.OutsideBodyDeclarationVisitor;
import com.librarian.hint.extraction.slicing.snippet.visitor.SimpleNameMarkVisitor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jdt.core.dom.*;
import org.eclipse.jdt.core.dom.rewrite.ASTRewrite;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.Document;
import org.eclipse.text.edits.TextEdit;

import java.io.File;
import java.util.*;

@Slf4j
public class MethodSlicingHelper {

    public static String trimWithLineNumbers(File slicedFile, List<Integer> lineNumberList) {
        // first, get method line number map
        CompilationUnit compilationUnit = JDTUtil.parseCode(slicedFile);

        // Mapping each Method Declaration and the corresponding list of line numbers to retain
        MethodLineVisitor methodLineVisitor = new MethodLineVisitor(lineNumberList, compilationUnit);
        compilationUnit.accept(methodLineVisitor);
        Map<MethodDeclaration, List<Integer>> methodLineNumberMap = methodLineVisitor.getMethodLineNumberMap();
        Set<Integer> lineNumberInMethodSet = methodLineVisitor.getLineNumberInMethodSet();

        // Then start to trim the java code in file
        // process the line numbers
        List<Integer> outsideMethodLineNumberList = new ArrayList<>();
        for (Integer lineNumber : lineNumberList) {
            if (!lineNumberInMethodSet.contains(lineNumber)) {
                outsideMethodLineNumberList.add(lineNumber);
            }
        }

        // resolve the body declaration contains the target line number outside the method declaration
        List<OutsideBodyDeclaration> outsideBodyDeclarationList = getOutsideBody(slicedFile, outsideMethodLineNumberList);

        // resolve the method declaration contains the target line number
        List<InsideMethodDeclaration> insideMethodDeclarationList = getInsideMethodBody(methodLineNumberMap);

        // transfer to source code
        // extract all the parent type declaration
        CompilationUnit blankCU = JDTUtil.createBlankUnit();

        Map<String, AbstractTypeDeclaration> parentTypeDeclarationMap = new HashMap<>();
        for (OutsideBodyDeclaration outsideBodyDeclaration : outsideBodyDeclarationList) {
            AbstractTypeDeclaration parentTypeDeclaration = outsideBodyDeclaration.getParentTypeDeclaration();
            String fullyQualifiedName = parentTypeDeclaration.getName().getFullyQualifiedName();

            if (!parentTypeDeclarationMap.containsKey(fullyQualifiedName)) {
                AbstractTypeDeclaration clonedParentDeclaration = (AbstractTypeDeclaration) ASTNode.copySubtree(
                        blankCU.getAST(), parentTypeDeclaration);
                clonedParentDeclaration.bodyDeclarations().clear();
                if (clonedParentDeclaration instanceof EnumDeclaration enumDeclaration) {
                    enumDeclaration.enumConstants().clear();
                }
                parentTypeDeclarationMap.put(fullyQualifiedName, clonedParentDeclaration);
            }
        }

        for (InsideMethodDeclaration insideMethodDeclaration : insideMethodDeclarationList) {
            AbstractTypeDeclaration parentTypeDeclaration = insideMethodDeclaration.getParentTypeDeclaration();
            String fullyQualifiedName = parentTypeDeclaration.getName().getFullyQualifiedName();

            if (!parentTypeDeclarationMap.containsKey(fullyQualifiedName)) {
                AbstractTypeDeclaration clonedParentDeclaration = (AbstractTypeDeclaration) ASTNode.copySubtree(
                        blankCU.getAST(), parentTypeDeclaration);
                clonedParentDeclaration.bodyDeclarations().clear();
                if (clonedParentDeclaration instanceof EnumDeclaration enumDeclaration) {
                    enumDeclaration.enumConstants().clear();
                }
                parentTypeDeclarationMap.put(fullyQualifiedName, clonedParentDeclaration);
            }
        }


        if (parentTypeDeclarationMap.size() != 1) {
            log.warn("ParentTypeDeclaration is more than one.");
        }

        for (OutsideBodyDeclaration outsideBodyDeclaration : outsideBodyDeclarationList) {
            BodyDeclaration bodyDeclaration = outsideBodyDeclaration.getBodyDeclaration();
            BodyDeclaration clonedbodyDeclaration = (BodyDeclaration) ASTNode.copySubtree(blankCU.getAST(), bodyDeclaration);
            String fullyQualifiedName = outsideBodyDeclaration.getParentTypeDeclaration().getName().getFullyQualifiedName();
            AbstractTypeDeclaration abstractTypeDeclaration = parentTypeDeclarationMap.get(fullyQualifiedName);
            abstractTypeDeclaration.bodyDeclarations().add(clonedbodyDeclaration);
        }

        for (InsideMethodDeclaration insideMethodDeclaration : insideMethodDeclarationList) {
            MethodDeclaration methodDeclaration = insideMethodDeclaration.getMethodDeclaration();
            MethodDeclaration clonedMethodDeclaration = (MethodDeclaration) ASTNode.copySubtree(blankCU.getAST(), methodDeclaration);
            String fullyQualifiedName = insideMethodDeclaration.getParentTypeDeclaration().getName().getFullyQualifiedName();
            AbstractTypeDeclaration abstractTypeDeclaration = parentTypeDeclarationMap.get(fullyQualifiedName);
            abstractTypeDeclaration.bodyDeclarations().add(clonedMethodDeclaration);
        }

        Collection<AbstractTypeDeclaration> parentTypeDeclarationList = parentTypeDeclarationMap.values();
        for (AbstractTypeDeclaration abstractTypeDeclaration : parentTypeDeclarationList) {
            blankCU.types().add(abstractTypeDeclaration);
        }

        // resolve the import statements that need to be retained
        List<ImportDeclaration> savedImportDeclarationList = getImportsForTypeDeclaration(slicedFile, parentTypeDeclarationList);

        for (ImportDeclaration importDeclaration : savedImportDeclarationList) {
            ImportDeclaration newImp = (ImportDeclaration) ASTNode.copySubtree(blankCU.getAST(), importDeclaration);
            List<ImportDeclaration> newImports = blankCU.imports();
            newImports.add(newImp);
        }

        String finalSlicedCode = transformToCode(blankCU);

        return finalSlicedCode.replaceAll("\n", " ")
                .replaceAll("\\s+", " ").strip();
    }

    private static String transformToCode(CompilationUnit compilationUnit) {
        Document doc = new Document(compilationUnit.toString());
        ASTRewrite rewrite = ASTRewrite.create(compilationUnit.getAST());
        compilationUnit.accept(new ASTVisitor() {
            @Override
            public boolean visit(Javadoc node) {
                rewrite.remove(node, null);
                return false;
            }
        });

        List<Comment> comments = new ArrayList<>(compilationUnit.getCommentList());
        comments.sort((a, b) -> {
            int endA = a.getStartPosition() + a.getLength();
            int endB = b.getStartPosition() + b.getLength();
            return Integer.compare(endB, endA);
        });

        comments.forEach(c -> {
            int start = c.getStartPosition();
            int len = c.getLength();
            try {
                doc.replace(start, len, "");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        try {
            TextEdit astEdits = rewrite.rewriteAST(doc, null);
            astEdits.apply(doc);
        } catch (BadLocationException e) {
            return compilationUnit.toString();
        }

        return doc.get();
    }

    private static List<OutsideBodyDeclaration> getOutsideBody(File slicedFile, List<Integer> outsideMethodLineNumberList) {
        List<OutsideBodyDeclaration> outsideBodyDeclarationList = new ArrayList<>();
        CompilationUnit compilationUnit = JDTUtil.parseCode(slicedFile);
        for (Integer lineNumber : outsideMethodLineNumberList) {
            OutsideBodyDeclarationVisitor visitor = new OutsideBodyDeclarationVisitor(compilationUnit, lineNumber);
            compilationUnit.accept(visitor);
            outsideBodyDeclarationList.addAll(visitor.getOutsideBodyDeclarationList());
        }
        return outsideBodyDeclarationList;
    }

    private static List<InsideMethodDeclaration> getInsideMethodBody(Map<MethodDeclaration, List<Integer>> methodLineNumberMap) {
        // Mapping each Method Declaration and the corresponding list of line numbers to retain
        List<InsideMethodDeclaration> insideMethodDeclarationList = new ArrayList<>();

        for (Map.Entry<MethodDeclaration, List<Integer>> entry : methodLineNumberMap.entrySet()) {
            MethodDeclaration methodDeclaration = entry.getKey();
            List<Integer> savedLineNumberList = entry.getValue();
            // trimming the method declaration
            MethodDeclaration trimmedMethod = new MethodTrimmer(methodDeclaration, savedLineNumberList).trimming();

            InsideMethodDeclaration insideMethodDeclaration = new InsideMethodDeclaration();
            insideMethodDeclaration.setTargetLineNumberList(entry.getValue());
            insideMethodDeclaration.setMethodDeclaration(trimmedMethod);
            insideMethodDeclaration.setParentTypeDeclaration(JDTUtil.getParentTypeDeclaration(methodDeclaration));
            insideMethodDeclarationList.add(insideMethodDeclaration);
        }
        return insideMethodDeclarationList;
    }


    private static List<ImportDeclaration> getImportsForTypeDeclaration(File slicedFile, Collection<AbstractTypeDeclaration> typeDeclarationList) {
        List<ImportDeclaration> importDeclarationList = JDTUtil.getImportDeclarations(slicedFile);
        List<ImportDeclaration> savedImportDeclarationList = new ArrayList<>();
        Set<String> usedTypeName = new HashSet<>();
        for (AbstractTypeDeclaration methodDeclaration : typeDeclarationList) {
            SimpleNameMarkVisitor simpleNameMarkVisitor = new SimpleNameMarkVisitor();
            methodDeclaration.accept(simpleNameMarkVisitor);
            List<String> typeNameList = simpleNameMarkVisitor.getTypeNameList();
            usedTypeName.addAll(typeNameList);
        }

        for (ImportDeclaration importDeclaration : importDeclarationList) {
            if (importDeclaration.isOnDemand()) savedImportDeclarationList.add(importDeclaration);
            else {
                String fullyQualifiedName = importDeclaration.getName().getFullyQualifiedName();
                String simpleClassName = ClassUtil.getSimpleClassName(fullyQualifiedName);
                boolean isFound = false;
                for (String typeName : usedTypeName) {
                    String simpleTypeName = ClassUtil.getSimpleClassName(ClassUtil.removeGenericType(typeName));
                    if (Objects.equals(simpleTypeName, simpleClassName)) {
                        isFound = true;
                        break;
                    }
                }
                if (isFound) {
                    savedImportDeclarationList.add(importDeclaration);
                }
            }
        }
        return savedImportDeclarationList;
    }
}

package com.librarian.brokenapi.analyzer.visitor;

import lombok.Getter;
import org.eclipse.jdt.core.dom.*;

public class PresentErrorVisitor extends ASTVisitor {
    private final Integer errorLineNumber;

    private final CompilationUnit compilationUnit;

    // the parent type declaration contains the error line
    @Getter
    private AbstractTypeDeclaration targetTypeDeclaration = null;

    // the parent method declaration contains the error line
    @Getter
    private MethodDeclaration targetMethodDeclaration = null;

    public PresentErrorVisitor(Integer errorLineNumber, CompilationUnit compilationUnit) {
        this.errorLineNumber = errorLineNumber;
        this.compilationUnit = compilationUnit;
    }

    @Override
    public boolean visit(TypeDeclaration node) {
        if (containsErrorLine(node)) {
            targetTypeDeclaration = node;
        }
        return super.visit(node);
    }

    @Override
    public boolean visit(EnumDeclaration node) {
        if (containsErrorLine(node)) {
            targetTypeDeclaration = node;
        }
        return super.visit(node);
    }

    @Override
    public boolean visit(RecordDeclaration node) {
        if (containsErrorLine(node)) {
            targetTypeDeclaration = node;
        }
        return super.visit(node);
    }

    @Override
    public boolean visit(AnnotationTypeDeclaration node) {
        if (containsErrorLine(node)) {
            targetTypeDeclaration = node;
        }
        return super.visit(node);
    }

    @Override
    public boolean visit(MethodDeclaration node) {
        if (containsErrorLine(node)) {
            targetMethodDeclaration = node;
        }
        return super.visit(node);
    }

    private boolean containsErrorLine(ASTNode node) {
        int startPosition = node.getStartPosition();
        int endPosition = node.getStartPosition() + node.getLength() - 1;
        int startLine = this.compilationUnit.getLineNumber(startPosition);
        int endLine = this.compilationUnit.getLineNumber(endPosition);
        return this.errorLineNumber >= startLine && this.errorLineNumber <= endLine;
    }
}

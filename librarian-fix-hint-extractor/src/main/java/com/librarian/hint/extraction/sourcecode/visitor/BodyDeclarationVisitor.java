package com.librarian.hint.extraction.sourcecode.visitor;

import org.eclipse.jdt.core.dom.*;

public class BodyDeclarationVisitor extends ASTVisitor {
    private final Integer targetLineNumber;

    private final CompilationUnit compilationUnit;

    private BodyDeclaration bodyDeclaration;

    public BodyDeclarationVisitor(CompilationUnit compilationUnit, Integer targetLineNumber) {
        this.compilationUnit = compilationUnit;
        this.targetLineNumber = targetLineNumber;
    }

    @Override
    public boolean visit(MethodDeclaration node) {
        int startLine = compilationUnit.getLineNumber(node.getStartPosition());
        int endLine = compilationUnit.getLineNumber(node.getStartPosition() + node.getLength() - 1);
        if (targetLineNumber >= startLine && targetLineNumber <= endLine) {
            this.bodyDeclaration = node;
        }
        return super.visit(node);
    }

    @Override
    public boolean visit(FieldDeclaration node) {
        int startLine = compilationUnit.getLineNumber(node.getStartPosition());
        int endLine = compilationUnit.getLineNumber(node.getStartPosition() + node.getLength() - 1);
        if (targetLineNumber >= startLine && targetLineNumber <= endLine) {
            this.bodyDeclaration = node;
        }
        return super.visit(node);
    }

    public BodyDeclaration getBodyDeclaration() {
        return bodyDeclaration;
    }
}

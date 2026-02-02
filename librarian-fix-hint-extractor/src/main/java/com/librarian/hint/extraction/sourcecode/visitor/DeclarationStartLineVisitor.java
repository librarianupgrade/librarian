package com.librarian.hint.extraction.sourcecode.visitor;

import org.eclipse.jdt.core.dom.*;

// make sure the CompilationUnit just contains one body declaration
public class DeclarationStartLineVisitor extends ASTVisitor {
    private final CompilationUnit compilationUnit;

    private BodyDeclaration bodyDeclaration;

    private Integer startLine;

    public DeclarationStartLineVisitor(CompilationUnit compilationUnit) {
        this.compilationUnit = compilationUnit;
    }

    @Override
    public boolean visit(MethodDeclaration node) {
        this.bodyDeclaration = node;
        this.startLine = compilationUnit.getLineNumber(node.getStartPosition());
        return super.visit(node);
    }

    @Override
    public boolean visit(FieldDeclaration node) {
        this.bodyDeclaration = node;
        this.startLine = compilationUnit.getLineNumber(node.getStartPosition());
        return super.visit(node);
    }

    public Integer getStartLine() {
        return startLine;
    }
}

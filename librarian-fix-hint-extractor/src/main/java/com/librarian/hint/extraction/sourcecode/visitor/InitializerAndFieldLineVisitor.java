package com.librarian.hint.extraction.sourcecode.visitor;

import org.eclipse.jdt.core.dom.ASTVisitor;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.FieldDeclaration;
import org.eclipse.jdt.core.dom.Initializer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class InitializerAndFieldLineVisitor extends ASTVisitor {

    private final CompilationUnit compilationUnit;

    private final Set<Integer> targetLineNumberSet;

    public InitializerAndFieldLineVisitor(CompilationUnit compilationUnit) {
        this.compilationUnit = compilationUnit;
        this.targetLineNumberSet = new HashSet<>();
    }

    @Override
    public boolean visit(FieldDeclaration node) {
        int endLine = compilationUnit.getLineNumber(node.getStartPosition() + node.getLength() - 1);
        targetLineNumberSet.add(endLine);
        return super.visit(node);
    }

    @Override
    public boolean visit(Initializer node) {
        int endLine = compilationUnit.getLineNumber(node.getStartPosition() + node.getLength() - 1);
        targetLineNumberSet.add(endLine);
        return super.visit(node);
    }

    public List<Integer> getTargetLineNuberList() {
        List<Integer> targetLineNumberList = new ArrayList<>(targetLineNumberSet);
        targetLineNumberList.sort(Integer::compareTo);
        return targetLineNumberList;
    }
}

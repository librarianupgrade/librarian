package com.librarian.brokenapi.analyzer;

import org.eclipse.jdt.core.dom.ASTVisitor;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.FieldDeclaration;
import org.eclipse.jdt.core.dom.VariableDeclarationFragment;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class LocateFieldByLineAndNameVisitor extends ASTVisitor {
    private final CompilationUnit compilationUnit;

    private final List<Integer> lineNumberList;

    private final Set<String> nameSet;

    private final List<FieldDeclaration> targetFieldDeclarationList;

    public LocateFieldByLineAndNameVisitor(CompilationUnit compilationUnit, List<Integer> lineNumberList, Set<String> nameSet) {
        this.compilationUnit = compilationUnit;
        this.lineNumberList = lineNumberList;
        this.nameSet = nameSet;
        this.targetFieldDeclarationList = new ArrayList<>();
    }

    @Override
    public boolean visit(FieldDeclaration node) {
        int startLine = compilationUnit.getLineNumber(node.getStartPosition());
        int endLine = compilationUnit.getLineNumber(node.getStartPosition() + node.getLength() - 1);
        String fieldName = ((VariableDeclarationFragment) node.fragments().get(0))
                .getName().getIdentifier();

        if (checkFieldDeclaration(startLine, endLine, fieldName)) {
            targetFieldDeclarationList.add(node);
        }
        return super.visit(node);
    }

    private boolean checkFieldDeclaration(Integer startLineNumber, Integer endLineNumber, String fieldName) {
        for (Integer targetLineNumber : lineNumberList) {
            if (targetLineNumber >= startLineNumber && targetLineNumber <= endLineNumber) {
                return true;
            }
        }
        return nameSet.contains(fieldName);
    }

    public List<FieldDeclaration> getTargetFieldDeclarationList() {
        return new ArrayList<>(targetFieldDeclarationList).stream().distinct().toList();
    }
}

package com.librarian.brokenapi.analyzer;

import org.eclipse.jdt.core.dom.ASTVisitor;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.Initializer;

import java.util.ArrayList;
import java.util.List;

public class LocateStaticInitializerVisitor extends ASTVisitor {
    private final CompilationUnit compilationUnit;

    private final List<Integer> lineNumberList;

    private final List<Initializer> targetStaticInitializerList;

    public LocateStaticInitializerVisitor(CompilationUnit compilationUnit, List<Integer> lineNumberList) {
        this.compilationUnit = compilationUnit;
        this.lineNumberList = lineNumberList;
        this.targetStaticInitializerList = new ArrayList<>();
    }

    @Override
    public boolean visit(Initializer node) {
        int startLine = compilationUnit.getLineNumber(node.getStartPosition());
        int endLine = compilationUnit.getLineNumber(node.getStartPosition() + node.getLength() - 1);
        if (checkFieldContainTargetLine(startLine, endLine)) {
            targetStaticInitializerList.add(node);
        }
        return super.visit(node);
    }

    private boolean checkFieldContainTargetLine(Integer startLineNumber, Integer endLineNumber) {
        for (Integer targetLineNumber : lineNumberList) {
            if (targetLineNumber >= startLineNumber && targetLineNumber <= endLineNumber) {
                return true;
            }
        }
        return false;
    }

    public List<Initializer> getTargetStaticInitializerList() {
        return targetStaticInitializerList;
    }
}

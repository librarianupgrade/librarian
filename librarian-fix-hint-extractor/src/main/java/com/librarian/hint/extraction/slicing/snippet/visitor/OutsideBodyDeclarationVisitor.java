package com.librarian.hint.extraction.slicing.snippet.visitor;

import com.librarian.common.util.JDTUtil;
import com.librarian.hint.extraction.slicing.snippet.OutsideBodyDeclaration;
import org.eclipse.jdt.core.dom.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OutsideBodyDeclarationVisitor extends ASTVisitor {

    private final CompilationUnit compilationUnit;

    private final Integer targetLineNumber;

    private final Map<BodyDeclaration, List<Integer>> bodyDeclarationMap = new HashMap<>();

    public OutsideBodyDeclarationVisitor(CompilationUnit compilationUnit, Integer targetLineNumber) {
        this.compilationUnit = compilationUnit;
        this.targetLineNumber = targetLineNumber;
    }

    @Override
    public boolean visit(Initializer node) {
        int start = node.getStartPosition();
        int end = start + node.getLength() - 1;
        int startLine = compilationUnit.getLineNumber(start);
        int endLine = compilationUnit.getLineNumber(end);
        if (targetLineNumber >= startLine && targetLineNumber <= endLine) {
            List<Integer> targetLineNumberList = bodyDeclarationMap.getOrDefault(node, new ArrayList<>());
            targetLineNumberList.add(targetLineNumber);
            bodyDeclarationMap.put(node, targetLineNumberList);
        }
        return super.visit(node);
    }

    @Override
    public boolean visit(FieldDeclaration node) {
        int start = node.getStartPosition();
        int end = start + node.getLength() - 1;
        int startLine = compilationUnit.getLineNumber(start);
        int endLine = compilationUnit.getLineNumber(end);
        if (targetLineNumber >= startLine && targetLineNumber <= endLine) {
            List<Integer> targetLineNumberList = bodyDeclarationMap.getOrDefault(node, new ArrayList<>());
            targetLineNumberList.add(targetLineNumber);
            bodyDeclarationMap.put(node, targetLineNumberList);
        }
        return super.visit(node);
    }

    @Override
    public boolean visit(EnumConstantDeclaration node) {
        int start = node.getStartPosition();
        int end = start + node.getLength() - 1;
        int startLine = compilationUnit.getLineNumber(start);
        int endLine = compilationUnit.getLineNumber(end);
        if (targetLineNumber >= startLine && targetLineNumber <= endLine) {
            List<Integer> targetLineNumberList = bodyDeclarationMap.getOrDefault(node, new ArrayList<>());
            targetLineNumberList.add(targetLineNumber);
            bodyDeclarationMap.put(node, targetLineNumberList);
        }
        return super.visit(node);
    }

    @Override
    public boolean visit(AnnotationTypeMemberDeclaration node) {
        int start = node.getStartPosition();
        int end = start + node.getLength() - 1;
        int startLine = compilationUnit.getLineNumber(start);
        int endLine = compilationUnit.getLineNumber(end);
        if (targetLineNumber >= startLine && targetLineNumber <= endLine) {
            List<Integer> targetLineNumberList = bodyDeclarationMap.getOrDefault(node, new ArrayList<>());
            targetLineNumberList.add(targetLineNumber);
            bodyDeclarationMap.put(node, targetLineNumberList);
        }
        return super.visit(node);
    }

    public List<OutsideBodyDeclaration> getOutsideBodyDeclarationList() {
        List<OutsideBodyDeclaration> outsideBodyDeclarationList = new ArrayList<>();

        for (Map.Entry<BodyDeclaration, List<Integer>> entry : bodyDeclarationMap.entrySet()) {
            BodyDeclaration bodyDeclaration = entry.getKey();
            List<Integer> targetLineNumberList = entry.getValue();

            OutsideBodyDeclaration outsideBodyDeclaration = new OutsideBodyDeclaration();
            outsideBodyDeclaration.setTargetLineNumberList(targetLineNumberList);
            outsideBodyDeclaration.setBodyDeclaration(bodyDeclaration);
            outsideBodyDeclaration.setParentTypeDeclaration(JDTUtil.getParentTypeDeclaration(bodyDeclaration));
            outsideBodyDeclarationList.add(outsideBodyDeclaration);
        }
        return outsideBodyDeclarationList;
    }
}

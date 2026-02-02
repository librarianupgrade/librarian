package com.librarian.hint.extraction.sourcecode.mapping.resolver;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.common.util.ClassUtil;
import com.librarian.hint.extraction.sourcecode.mapping.RefactoringResolver;
import gr.uom.java.xmi.UMLClass;
import gr.uom.java.xmi.diff.MoveClassRefactoring;
import org.refactoringminer.api.Refactoring;

import java.util.Objects;

public class MoveClassResolver implements RefactoringResolver {
    @Override
    public ApiSignature mapping(Refactoring refactoring, ApiSignature apiSignature) {
        ApiSignature clone = apiSignature.clone();

        MoveClassRefactoring moveClassRefactoring = (MoveClassRefactoring) refactoring;
        UMLClass movedClass = moveClassRefactoring.getMovedClass();
        clone.setClassName(movedClass.getName());
        return clone;
    }

    @Override
    public boolean preCheck(Refactoring refactoring, ApiSignature apiSignature) {
        MoveClassRefactoring moveClassRefactoring = (MoveClassRefactoring) refactoring;
        String originalClassName = moveClassRefactoring.getOriginalClass().getName();
        String targetClassName = ClassUtil.removeGenericType(apiSignature.getClassName());
        if (Objects.equals(originalClassName, targetClassName)) return true;
        return Objects.equals(ClassUtil.getSimpleClassName(originalClassName), ClassUtil.getSimpleClassName(targetClassName));
    }
}

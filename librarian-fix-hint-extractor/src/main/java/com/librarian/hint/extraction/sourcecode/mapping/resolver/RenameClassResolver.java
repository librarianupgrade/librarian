package com.librarian.hint.extraction.sourcecode.mapping.resolver;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.common.util.ClassUtil;
import com.librarian.hint.extraction.sourcecode.mapping.RefactoringResolver;
import gr.uom.java.xmi.UMLClass;
import gr.uom.java.xmi.diff.RenameClassRefactoring;
import org.refactoringminer.api.Refactoring;

import java.util.Objects;

public class RenameClassResolver implements RefactoringResolver {
    @Override
    public ApiSignature mapping(Refactoring refactoring, ApiSignature apiSignature) {
        ApiSignature clone = apiSignature.clone();

        RenameClassRefactoring renameClassRefactoring = (RenameClassRefactoring) refactoring;
        UMLClass renamedClass = renameClassRefactoring.getRenamedClass();
        clone.setClassName(renamedClass.getName());
        return clone;
    }

    @Override
    public boolean preCheck(Refactoring refactoring, ApiSignature apiSignature) {
        RenameClassRefactoring renameClassRefactoring = (RenameClassRefactoring) refactoring;

        String originalClassName = renameClassRefactoring.getOriginalClass().getName();
        String targetClassName = ClassUtil.removeGenericType(apiSignature.getClassName());
        if (Objects.equals(originalClassName, targetClassName)) return true;
        return Objects.equals(ClassUtil.getSimpleClassName(originalClassName), ClassUtil.getSimpleClassName(targetClassName));
    }
}

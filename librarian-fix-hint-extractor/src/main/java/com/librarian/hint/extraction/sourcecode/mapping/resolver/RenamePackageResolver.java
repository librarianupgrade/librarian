package com.librarian.hint.extraction.sourcecode.mapping.resolver;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.hint.extraction.sourcecode.mapping.RefactoringResolver;
import gr.uom.java.xmi.diff.PackageLevelRefactoring;
import gr.uom.java.xmi.diff.RenamePackageRefactoring;
import org.refactoringminer.api.Refactoring;

import java.util.List;
import java.util.Objects;

public class RenamePackageResolver implements RefactoringResolver {
    @Override
    public ApiSignature mapping(Refactoring refactoring, ApiSignature apiSignature) {
        ApiSignature clone = apiSignature.clone();

        RenamePackageRefactoring renamePackageRefactoring = (RenamePackageRefactoring) refactoring;
        String className = apiSignature.getClassName();
        List<PackageLevelRefactoring> moveClassRefactorings = renamePackageRefactoring.getMoveClassRefactorings();
        for (PackageLevelRefactoring moveClassRefactoring : moveClassRefactorings) {
            String originalClassName = moveClassRefactoring.getOriginalClassName();
            if (Objects.equals(originalClassName, className)) {
                String movedClassName = moveClassRefactoring.getMovedClassName();
                clone.setClassName(movedClassName);
                break;
            }
        }
        return clone;
    }

    @Override
    public boolean preCheck(Refactoring refactoring, ApiSignature apiSignature) {
        RenamePackageRefactoring renamePackageRefactoring = (RenamePackageRefactoring) refactoring;
        String className = apiSignature.getClassName();
        List<PackageLevelRefactoring> moveClassRefactorings = renamePackageRefactoring.getMoveClassRefactorings();
        for (PackageLevelRefactoring moveClassRefactoring : moveClassRefactorings) {
            String originalClassName = moveClassRefactoring.getOriginalClassName();
            if (Objects.equals(originalClassName, className)) {
                return true;
            }
        }
        return false;
    }
}

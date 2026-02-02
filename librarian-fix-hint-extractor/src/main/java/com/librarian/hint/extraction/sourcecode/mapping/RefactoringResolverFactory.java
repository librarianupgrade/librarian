package com.librarian.hint.extraction.sourcecode.mapping;

import com.librarian.hint.extraction.sourcecode.mapping.resolver.*;
import org.refactoringminer.api.RefactoringType;

public class RefactoringResolverFactory {

    public static RefactoringResolver getResolver(RefactoringType refactoringType) {
        switch (refactoringType) {
            case CHANGE_PARAMETER_TYPE -> {
                return new ChangeParameterResolver();
            }
            case RENAME_METHOD -> {
                return new RenameMethodResolver();
            }
            case RENAME_CLASS -> {
                return new RenameClassResolver();
            }
            case MOVE_CLASS -> {
                return new MoveClassResolver();
            }
            case CHANGE_ATTRIBUTE_TYPE -> {
                return new ChangeAttributeTypeResolver();
            }
            case CHANGE_RETURN_TYPE -> {
                return new ChangeReturnTypeResolver();
            }
            case MOVE_PACKAGE -> {
                return new MovePackageResolver();
            }
            case RENAME_PACKAGE -> {
                return new RenamePackageResolver();
            }
            default -> {
                return null;
            }
        }
    }

    public static RefactoringResolver getClassResolver(RefactoringType refactoringType) {
        switch (refactoringType) {
            case RENAME_CLASS -> {
                return new RenameClassResolver();
            }
            case MOVE_CLASS -> {
                return new MoveClassResolver();
            }
            case CHANGE_ATTRIBUTE_TYPE -> {
                return new ChangeAttributeTypeResolver();
            }
            case MOVE_PACKAGE -> {
                return new MovePackageResolver();
            }
            case RENAME_PACKAGE -> {
                return new RenamePackageResolver();
            }
            default -> {
                return null;
            }
        }
    }

    public static RefactoringResolver getMethodResolver(RefactoringType refactoringType) {
        switch (refactoringType) {
            case CHANGE_PARAMETER_TYPE -> {
                return new ChangeParameterResolver();
            }
            case RENAME_METHOD -> {
                return new RenameMethodResolver();
            }
            case CHANGE_RETURN_TYPE -> {
                return new ChangeReturnTypeResolver();
            }
            default -> {
                return null;
            }
        }
    }
}

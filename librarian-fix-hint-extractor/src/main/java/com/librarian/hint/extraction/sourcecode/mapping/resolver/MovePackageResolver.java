package com.librarian.hint.extraction.sourcecode.mapping.resolver;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.hint.extraction.sourcecode.mapping.RefactoringResolver;
import org.refactoringminer.api.Refactoring;

public class MovePackageResolver implements RefactoringResolver {
    @Override
    public ApiSignature mapping(Refactoring refactoring, ApiSignature apiSignature) {
        ApiSignature clone = apiSignature.clone();
        return clone;
    }

    @Override
    public boolean preCheck(Refactoring refactoring, ApiSignature apiSignature) {
        return false;
    }
}

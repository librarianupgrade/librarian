package com.librarian.hint.extraction.sourcecode.mapping;

import com.librarian.brokenapi.analyzer.ApiSignature;
import org.refactoringminer.api.Refactoring;

public interface RefactoringResolver {
    default ApiSignature handle(Refactoring refactoring, ApiSignature apiSignature) {
        if (preCheck(refactoring, apiSignature)) {
            return mapping(refactoring, apiSignature);
        } else {
            return null;
        }
    }

    ApiSignature mapping(Refactoring refactoring, ApiSignature apiSignature);

    // Verifies if the refactoring corresponds to the provided API signature.
    boolean preCheck(Refactoring refactoring, ApiSignature apiSignature);

}

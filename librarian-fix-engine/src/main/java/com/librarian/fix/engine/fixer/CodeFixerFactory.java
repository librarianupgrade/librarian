package com.librarian.fix.engine.fixer;

import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.brokenapi.analyzer.locator.ErrorProblemLocation;

public class CodeFixerFactory {
    public static CodeFixer getCodeFixer(BrokenApiUsage brokenApiUsage) {
        BrokenApi brokenApi = brokenApiUsage.getBrokenApi();
        String errorType = brokenApi.getErrorType();
        switch (errorType) {
            case "AbstractMethodMustBeImplemented" -> {
                ErrorProblemLocation errorProblemLocation = brokenApi.getErrorProblemLocation();
                if (errorProblemLocation != null) {
                    return new RuleCodeFixer();
                } else {
                    return new LLMCodeFixer();
                }
            }
            case "MethodMustOverrideOrImplement" -> {
                return new RuleCodeFixer();
            }
            default -> {
                return new LLMCodeFixer();
            }
        }
    }
}

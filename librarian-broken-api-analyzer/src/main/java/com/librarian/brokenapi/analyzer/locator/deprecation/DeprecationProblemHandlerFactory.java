package com.librarian.brokenapi.analyzer.locator.deprecation;

import com.librarian.brokenapi.analyzer.locator.deprecation.handler.UsingDeprecatedConstructorHandler;
import com.librarian.brokenapi.analyzer.locator.deprecation.handler.UsingDeprecatedFieldHandler;
import com.librarian.brokenapi.analyzer.locator.deprecation.handler.UsingDeprecatedMethodHandler;
import com.librarian.brokenapi.analyzer.locator.deprecation.handler.UsingDeprecatedTypeHandler;

public class DeprecationProblemHandlerFactory {

    public static DeprecationHandler getHandler(String deprecationType) {
        return switch (deprecationType) {
            case "UsingDeprecatedMethod" -> new UsingDeprecatedMethodHandler();
            case "UsingDeprecatedConstructor" -> new UsingDeprecatedConstructorHandler();
            case "UsingDeprecatedType" -> new UsingDeprecatedTypeHandler();
            case "UsingDeprecatedField" -> new UsingDeprecatedFieldHandler();
            default -> null;
        };
    }
}

package com.librarian.brokenapi.analyzer.locator.error.handler;


import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.maven.dependency.DependencyNode;

public class CannotThrowTypeHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        return null;
    }
}

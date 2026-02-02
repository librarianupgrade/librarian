package com.librarian.brokenapi.analyzer.locator.error;


import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.maven.dependency.DependencyNode;

public interface ErrorHandler {
    DependencyNode handle(BrokenApi errorResult);
}

package com.librarian.brokenapi.analyzer.locator.deprecation;

import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.maven.dependency.DependencyNode;

public interface DeprecationHandler {
    DependencyNode handle(BrokenApi brokenApi);
}

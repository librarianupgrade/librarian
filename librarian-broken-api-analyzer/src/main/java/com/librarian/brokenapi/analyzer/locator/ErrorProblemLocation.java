package com.librarian.brokenapi.analyzer.locator;

import com.librarian.ast.analyzer.domain.ErrorResult;
import com.librarian.maven.dependency.DependencyNode;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ErrorProblemLocation {

    private String groupId;

    private String artifactId;

    private String moduleName;

    private String oldVersion;

    private String newVersion;

    private ErrorResult errorResult;

    private boolean transitiveDependencyRemoved;

    private DependencyNode transitiveDependency;

    public ErrorProblemLocation() {
        this.transitiveDependencyRemoved = false;
        this.transitiveDependency = null;
    }

    public String getSignature() {
        return groupId + " : " + artifactId + " : " + oldVersion + " : " + newVersion;
    }

    @Override
    public String toString() {
        return this.getSignature();
    }
}

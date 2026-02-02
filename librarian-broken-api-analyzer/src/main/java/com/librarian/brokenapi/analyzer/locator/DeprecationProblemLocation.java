package com.librarian.brokenapi.analyzer.locator;

import com.librarian.ast.analyzer.domain.DeprecationResult;
import lombok.Data;

@Data
public class DeprecationProblemLocation {

    private String groupId;

    private String artifactId;

    private String oldVersion;

    private String newVersion;

    private String moduleName;

    private String modulePath;

    private DeprecationResult deprecationResult;

    public String getSignature() {
        return groupId + ":" + artifactId + ":" + oldVersion + ":" + newVersion;
    }
}

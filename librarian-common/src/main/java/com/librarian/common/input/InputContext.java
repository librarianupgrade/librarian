package com.librarian.common.input;

import lombok.Data;

import java.io.File;

@Data
public class InputContext {
    private File projectDir;

    private File fixSpaceDir;

    private File cacheDir;

    private Integer maxRetryCount;

    private File libraryDatabaseDir;

    private String accessToken;

    private boolean local;

    private boolean skipFix;

    private boolean includeUsageChange;

    private boolean includeJavadoc;

    private boolean includeSignatureChange;

    private boolean includeSlicing;

    private boolean includeRefine;

    private InputProjectContext inputProjectContext;
}

package com.librarian.hint.extraction.sourcecode.localization.entity;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.common.enums.ApiTypeEnum;
import lombok.Data;

import java.io.File;

@Data
public abstract class ApiLocation {
    private ApiTypeEnum apiType;

    private File locatedFile;

    private Integer startLineNumber;

    private Integer endLineNumber;

    private ApiSignature locatedApiSignature; // the shadow API that invokes the broken API

    private ApiSignature targetApiSignature; // the invoked broken API
}

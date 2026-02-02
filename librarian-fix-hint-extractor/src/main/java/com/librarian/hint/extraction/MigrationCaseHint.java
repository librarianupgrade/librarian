package com.librarian.hint.extraction;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.hint.extraction.sourcecode.CodeChangeMapping;
import lombok.Data;

import java.util.List;

@Data
public class MigrationCaseHint {
    private ApiSignature mappedApiSignature;

    private String clientSlicedCode;

    private List<CodeChangeMapping> codeChangeMappingList;

    // if the Api signature is null, just return the empty instance
    public static MigrationCaseHint emptyInstance() {
        MigrationCaseHint migrationCaseHint = new MigrationCaseHint();
        migrationCaseHint.setClientSlicedCode("");
        migrationCaseHint.setCodeChangeMappingList(List.of());
        return migrationCaseHint;
    }
}

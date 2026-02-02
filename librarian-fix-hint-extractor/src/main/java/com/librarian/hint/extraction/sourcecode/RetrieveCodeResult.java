package com.librarian.hint.extraction.sourcecode;

import com.librarian.hint.extraction.similiarity.CodeSimilarityResult;
import lombok.Data;

import java.util.List;

@Data
public class RetrieveCodeResult {
    private List<CodeChangeMapping> codeChangeMappingList;

    private List<CodeSimilarityResult> oldLibraryCodeSimilarityList;
}

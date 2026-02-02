package com.librarian.hint.extraction.sourcecode;

import com.librarian.hint.extraction.slicing.SlicingResult;
import com.librarian.hint.extraction.sourcecode.localization.entity.ApiLocation;
import lombok.Data;

@Data
public class SourceCodeExtractionResult implements Comparable<SourceCodeExtractionResult> {
    private ApiLocation apiLocation;

    private SlicingResult slicingResult;

    public SourceCodeExtractionResult(ApiLocation apiLocation, SlicingResult slicingResult) {
        this.apiLocation = apiLocation;
        this.slicingResult = slicingResult;
    }

    @Override
    public int compareTo(SourceCodeExtractionResult other) {
        String slicedCode = this.getSlicingResult().getSlicedCode();
        String otherSlicedCode = other.getSlicingResult().getSlicedCode();
        return slicedCode.length() - otherSlicedCode.length();
    }
}

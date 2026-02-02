package com.librarian.hint.extraction.slicing;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class SlicingResult {

    // the criterion line number of the slicing
    private Integer criterionLineNumber;

    // the line numbers be tainted
    private List<Integer> taintedLineNumbers;

    // the sliced code
    private String slicedCode;

    public SlicingResult(Integer criterionLineNumber, List<Integer> taintedLineNumbers, String slicedCode) {
        this.criterionLineNumber = criterionLineNumber;
        this.taintedLineNumbers = taintedLineNumbers;
        this.slicedCode = slicedCode;
    }
}

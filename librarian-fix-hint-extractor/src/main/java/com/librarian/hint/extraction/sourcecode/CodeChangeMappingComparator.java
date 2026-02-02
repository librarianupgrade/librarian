package com.librarian.hint.extraction.sourcecode;

import java.util.Comparator;

public class CodeChangeMappingComparator implements Comparator<CodeChangeMapping> {
    @Override
    public int compare(CodeChangeMapping o1, CodeChangeMapping o2) {
        double score1 = o1.getSimilarityScore();
        double score2 = o2.getSimilarityScore();
        return Double.compare(score2, score1);
    }
}

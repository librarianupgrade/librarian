package com.librarian.mapping;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class MappingEntry {
    private int srcLine; // 1-based
    private int dstLine; // 1-based; -1 indicates unmapped (no mapping)
    private String reason; // MATCH/ANCESTOR/NEIGHBOR/MYERS/UNMAPPED
    private String nodeType;
    private double confidence; // 0~1

    MappingEntry(int s, int d, String r, String t, double c) {
        srcLine = s;
        dstLine = d;
        reason = r;
        nodeType = t;
        confidence = c;
    }
}

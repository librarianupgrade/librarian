package com.librarian.mapping;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileWriter;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LineMappingResult {

    private final List<MappingEntry> mapEntries;

    private final List<String> srcLines;

    public LineMappingResult(List<MappingEntry> mapEntries, List<String> srcLines) {
        this.mapEntries = mapEntries;
        this.srcLines = srcLines;
    }

    public List<MappingEntry> getMapEntries() {
        return mapEntries;
    }

    public Map<Integer, Integer> getLineMap() {
        Map<Integer, Integer> lineMap = new HashMap<>();
        for (MappingEntry mappingEntry : mapEntries) {
            lineMap.put(mappingEntry.getSrcLine(), mappingEntry.getDstLine());
        }
        return lineMap;
    }

    public File writeToCSV(File csvFile) {
        String string = this.toString();
        return new FileWriter(FileUtil.file(csvFile)).write(string);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("srcLine,dstLine,reason,nodeType,confidence,srcText\n");
        for (MappingEntry e : mapEntries) {
            String srcText = e.getSrcLine() <= srcLines.size() ? srcLines.get(e.getSrcLine() - 1).strip() : "";
            sb.append(e.getSrcLine()).append(',')
                    .append(e.getDstLine()).append(',')
                    .append(e.getReason()).append(',')
                    .append(StatementMappingHelper.csvEscape(e.getNodeType())).append(',')
                    .append(String.format(java.util.Locale.ROOT, "%.2f", e.getConfidence())).append(',')
                    .append(StatementMappingHelper.csvEscape(srcText)).append('\n');
        }
        return sb.toString();
    }
}

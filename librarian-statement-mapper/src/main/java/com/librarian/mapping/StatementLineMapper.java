package com.librarian.mapping;

import com.github.gumtreediff.matchers.MappingStore;
import com.github.gumtreediff.tree.Tree;
import com.librarian.common.util.StringSimilarityUtil;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.*;


/**
 * 将 GumTree 的节点映射下沉到行级映射；必要时用字符串相似度回退补齐。
 */
public class StatementLineMapper {

    private final static Double SIM_THRESHOLD = 0.35D;

    public static LineMappingResult compute(File src, File dst) throws IOException {
        return compute(src.toPath(), dst.toPath(), Charset.defaultCharset());
    }

    public static LineMappingResult compute(Path src, Path dst, Charset cs) throws IOException {
        List<String> srcLines = StatementMappingHelper.readLines(src, cs); // 为了行号与真实文件一致，不在这里过滤注释
        List<String> dstLines = StatementMappingHelper.readLines(dst, cs);

        // 新增：字符偏移 -> 行号 的索引
        StatementMappingHelper.LineIndex srcIdx = StatementMappingHelper.buildLineIndex(src, cs);
        StatementMappingHelper.LineIndex dstIdx = StatementMappingHelper.buildLineIndex(dst, cs);

        MappingStore mappingStore = GumTreeAdapter.computeMappings(src.toFile(), dst.toFile());
        // 建立：源文件每一行 -> 候选目标行（通过覆盖该行的最小 AST 节点映射）
        Map<Integer, List<MappingEntry>> candidates = new HashMap<>();

        // 收集所有源节点及其行区间
        mappingStore.asSet().forEach(mapping -> {
            Tree first = mapping.first;
            Tree second = mapping.second;
            int sStartOff = first.getPos();
            int sLen = first.getLength();
            int dStartOff = second.getPos();

            int sLine = offsetToLine(srcIdx, sStartOff);
            int dLine = offsetToLine(dstIdx, dStartOff);
            int sEndLine = offsetToLine(srcIdx, sStartOff + Math.max(0, sLen - 1));

            for (int ln = sLine; ln <= sEndLine; ln++)
                if (ln > 0) {
                    double conf = nodeConfidence(first, second, srcLines.get(Math.min(ln - 1, srcLines.size() - 1)), dstLines, dLine);
                    candidates.computeIfAbsent(ln, k -> new ArrayList<>())
                            .add(new MappingEntry(ln, dLine, "MATCH", second.getType().name, conf));
                }
        });

        // 对每一行选择最佳候选；若无候选，尝试向上（祖先）和邻居插值；最后用 Myers 回退
        int[] myers = LineMappingFallback.buildLineMap(srcLines, dstLines);
        List<MappingEntry> out = new ArrayList<>();
        for (int i = 1; i <= srcLines.size(); i++) {
            List<MappingEntry> csList = candidates.getOrDefault(i, List.of());
            MappingEntry chosen = null;
            if (!csList.isEmpty()) {
                chosen = csList.stream().max(Comparator.comparingDouble(MappingEntry::getConfidence)).orElse(null);
            }
            if (chosen == null) {
                // 祖先近邻：找覆盖该行的已映射父节点（通过相邻行的候选近似）
                MappingEntry neighbor = bestNeighbor(candidates, i);
                if (neighbor != null)
                    chosen = new MappingEntry(i, neighbor.getDstLine(), "NEIGHBOR", neighbor.getNodeType(), neighbor.getConfidence() * 0.9);
            }
            if (chosen == null) {
                int my = myers[i - 1];
                if (my >= 0) chosen = new MappingEntry(i, Math.min(my + 1, dstLines.size()), "MYERS", "-", 0.4);
            }
            if (chosen == null) chosen = new MappingEntry(i, -1, "UNMAPPED", "-", 0.0);
            out.add(chosen);
        }

        // filter the mapping entry list
        List<MappingEntry> filteredEntryList = new ArrayList<>();
        for (MappingEntry mappingEntry : out) {
            if (mappingEntry.getDstLine() > 0) {
                String srcLine = srcLines.get(mappingEntry.getSrcLine() - 1);
                String dstLine = dstLines.get(mappingEntry.getDstLine() - 1);
                if (StringSimilarityUtil.levenshteinSimilarity(srcLine, dstLine) < SIM_THRESHOLD) {
                    mappingEntry.setDstLine(-1);
                    mappingEntry.setReason("UNMAPPED");
                    mappingEntry.setNodeType("-");
                    mappingEntry.setConfidence(0.0);
                }
            }
            filteredEntryList.add(mappingEntry);
        }
        return new LineMappingResult(filteredEntryList, srcLines);
    }

    private static int offsetToLine(StatementMappingHelper.LineIndex idx, int offset) {
        return idx == null ? -1 : idx.toLine(offset);
    }

    private static double nodeConfidence(Tree s, Tree d, String srcLine, List<String> dstLines, int dLine) {
        double typeScore = s.getType() == d.getType() ? 0.5 : 0.3;
        double textScore = 0.0;
        if (dLine > 0 && dLine <= dstLines.size()) {
            textScore = StringSimilarityUtil.levenshteinSimilarity(srcLine, dstLines.get(dLine - 1));
        }
        return Math.min(1.0, typeScore + 0.6 * textScore);
    }


    private static MappingEntry bestNeighbor(Map<Integer, List<MappingEntry>> cand, int line) {
        for (int radius = 1; radius <= 5; radius++) {
            var left = cand.get(line - radius);
            var right = cand.get(line + radius);
            MappingEntry l = left == null ? null : left.stream().max(Comparator.comparingDouble(MappingEntry::getConfidence)).orElse(null);
            MappingEntry r = right == null ? null : right.stream().max(Comparator.comparingDouble(MappingEntry::getConfidence)).orElse(null);
            if (l != null && r != null) return l.getConfidence() >= r.getConfidence() ? l : r;
            if (l != null) return l;
            if (r != null) return r;
        }
        return null;
    }
}
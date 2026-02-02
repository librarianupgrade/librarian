package com.librarian.mapping;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class StatementMappingHelper {
    public static List<String> readLines(Path p, Charset cs) throws IOException {
        return Files.readAllLines(p, cs);
    }

    public static String csvEscape(String s) {
        if (s == null) return "";
        String t = s.replace("\"", "\"\"");
        if (t.contains(",") || t.contains("\n") || t.contains("\r") || t.contains("\""))
            return '"' + t + '"';
        return t;
    }

    /**
     * 将字符偏移映射为行号的索引（1-based）。
     */
    public static final class LineIndex {
        final int[] lineStarts; // 每行起始字符偏移（含第1行的0）
        final int length;      // 文本总长度

        LineIndex(int[] ls, int len) {
            this.lineStarts = ls;
            this.length = len;
        }

        int toLine(int offset) {
            if (offset < 0) return -1;
            if (offset >= length) offset = Math.max(0, length - 1);
            int i = Arrays.binarySearch(lineStarts, offset);
            if (i >= 0) return i + 1;
            int ins = -i - 2; // 小于等于offset的最大行起点
            return Math.max(0, ins) + 1;
        }
    }

    public static LineIndex buildLineIndex(Path p, Charset cs) throws IOException {
        byte[] bytes = Files.readAllBytes(p);
        String text = new String(bytes, cs);
        List<Integer> starts = new ArrayList<>();
        starts.add(0);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n') {
                // Unix 或 Windows 的第二个字符
                starts.add(i + 1);
            } else if (c == '\r') {
                // 兼容老式 Mac 或单独的 \r
                if (i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    // Windows: \r\n —— 行从 \n 之后开始
                    starts.add(i + 2);
                    i++; // 跳过 \n
                } else {
                    // 单独的 \r
                    starts.add(i + 1);
                }
            }
        }
        int[] arr = new int[starts.size()];
        for (int i = 0; i < starts.size(); i++) arr[i] = starts.get(i);
        return new LineIndex(arr, text.length());
    }
}

package com.librarian.mapping;

import com.librarian.common.util.StringSimilarityUtil;

import java.util.Arrays;
import java.util.List;

/**
 * Line-level fallback mapping, using string similarity for the mapping.
 */
public class LineMappingFallback {

    public static int[] buildLineMap(List<String> a, List<String> b) {
        int n = a.size();
        int[] map = new int[n];
        Arrays.fill(map, -1);

        for (int i = 0; i < n; i++) {
            int target = -1;
            double targetSimScore = -1.0;

            String s1 = a.get(i);
            for (int j = 0; j < b.size(); j++) {
                String s2 = b.get(j);
                double simScore = StringSimilarityUtil.levenshteinSimilarity(s1, s2);
                if (simScore > targetSimScore) {
                    target = j;
                    targetSimScore = simScore;
                }
            }
            map[i] = target;
        }
        return map;
    }
}


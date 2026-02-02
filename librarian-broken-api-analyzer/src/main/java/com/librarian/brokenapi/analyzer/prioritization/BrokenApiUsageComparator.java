package com.librarian.brokenapi.analyzer.prioritization;

import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.common.enums.ApiTypeEnum;

import java.util.Comparator;
import java.util.Set;

public class BrokenApiUsageComparator implements Comparator<BrokenApiUsage> {

    private final Set<String> SPECIAL_ERROR_TYPE = Set.of("MethodMustOverrideOrImplement", "AbstractMethodMustBeImplemented");

    private int getPriority(BrokenApiUsage brokenApiUsage) {
        String errorType = brokenApiUsage.getBrokenApi().getErrorType();

        if (SPECIAL_ERROR_TYPE.contains(errorType)) return -1;

        ApiTypeEnum brokenApiType = brokenApiUsage.getBrokenApiType();

        if (brokenApiType == null) {
            return Integer.MAX_VALUE;
        }

        switch (brokenApiType) {
            case CLASS -> {
                return 0;
            }
            case FIELD -> {
                return 1;
            }
            case METHOD -> {
                return 2;
            }
            case CONSTRUCTOR -> {
                return 3;
            }
            case ABSTRACT_METHOD -> {
                return 4;
            }
            case IMPORT -> {
                return 5;
            }
            default -> {
                return Integer.MAX_VALUE;
            }
        }
    }

    @Override
    public int compare(BrokenApiUsage o1, BrokenApiUsage o2) {
        int cmp = getPriority(o1) - getPriority(o2);
        if (cmp != 0) return cmp;

        return o1.getBrokenApi().getErrorLineNumber() - o2.getBrokenApi().getErrorLineNumber();
    }
}

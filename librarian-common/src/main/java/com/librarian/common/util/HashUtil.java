package com.librarian.common.util;

import net.openhft.hashing.LongHashFunction;

public class HashUtil {
    private static final LongHashFunction H = LongHashFunction.wy_3(2773L);

    public static Long hashString(String str) {
        if (str == null) return 0L;
        return H.hashChars(str);
    }
}

package com.librarian.ast.analyzer.enums;

import org.eclipse.jdt.core.JavaCore;

/**
 * Define the JDK version for the Java project being detected.
 */
public enum JDKVersionEnum {
    JDK_1_8(JavaCore.VERSION_1_8),
    JDK_11(JavaCore.VERSION_11),
    JDK_17(JavaCore.VERSION_17),
    JDK_23(JavaCore.VERSION_23);

    final String jdkVersion;

    JDKVersionEnum(String jdkVersion) {
        this.jdkVersion = jdkVersion;
    }

    public String getJdkVersion() {
        return jdkVersion;
    }

    public static JDKVersionEnum getJDKVersion(final String name) {
        return switch (name) {
            case "1.8" -> JDK_1_8;
            case "11" -> JDK_11;
            case "17" -> JDK_17;
            case "23" -> JDK_23;
            default -> JDK_1_8;
        };
    }

    public static JDKVersionEnum getLatestJDKVersion() {
        return JDK_23;
    }
}

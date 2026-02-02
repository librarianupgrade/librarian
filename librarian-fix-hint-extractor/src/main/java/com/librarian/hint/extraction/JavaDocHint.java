package com.librarian.hint.extraction;

import lombok.Data;

@Data
public class JavaDocHint {
    private String javaDocContent;

    public static JavaDocHint emptyInstance() {
        JavaDocHint javaDocHint = new JavaDocHint();
        javaDocHint.setJavaDocContent(null);
        return javaDocHint;
    }
}

package com.librarian.common.global;

import lombok.Getter;

@Getter
public class GlobalVariable {
    // Time consumed for identifying errors in the project
    public static Long ERROR_IDENTIFICATION_TIME = 0L;

    // Time consumed for extracting fix hints
    public static Long FIX_HINT_EXTRACTION_TIME = 0L;

    // Time consumed for LLM-based fixes
    public static Long LLM_FIX_TIME = 0L;

    // Counter for the order of code in the prompt
    public static Integer CODE_IN_PROMPT_FILE_COUNT = 0;

    // Counter for the order of LLM prompt
    public static Integer PROMPT_LLM_CODE_FILE_COUNT = 0;

    // Counter for the order of fixed code
    public static Integer FIX_CODE_FILE_COUNT = 0;
}

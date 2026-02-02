package com.librarian.hint.extraction;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.librarian.hint.extraction.sourcecode.CodeChangeMapping;
import lombok.Data;

import java.util.List;

@Data
public class FixHint {
    private JavaDocHint javaDocHint;
    private MigrationCaseHint migrationCaseHint;

    public FixHint(JavaDocHint javaDocHint, MigrationCaseHint migrationCaseHint) {
        this.javaDocHint = javaDocHint;
        this.migrationCaseHint = migrationCaseHint;
    }

    public boolean isEmpty() {
        if (javaDocHint != null) {
            if (StrUtil.isNotEmpty(javaDocHint.getJavaDocContent())) return false;
        }
        if (migrationCaseHint != null) {
            List<CodeChangeMapping> codeChangeMappingList = migrationCaseHint.getCodeChangeMappingList();
            if (CollUtil.isNotEmpty(codeChangeMappingList)) return false;
        }
        return true;
    }
}

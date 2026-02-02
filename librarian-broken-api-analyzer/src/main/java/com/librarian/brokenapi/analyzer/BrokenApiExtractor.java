package com.librarian.brokenapi.analyzer;

import cn.hutool.core.io.FileUtil;
import com.librarian.ast.analyzer.CompilationErrorExtractor;
import com.librarian.ast.analyzer.EnhancedMavenProjectCompilationAnalyzer;
import com.librarian.ast.analyzer.result.ExtractCompilationErrorResult;
import com.librarian.brokenapi.analyzer.result.ExtractBrokenApiResult;
import com.librarian.common.enums.FixTypeEnum;
import com.librarian.common.input.InputProjectContext;

import java.io.File;
import java.util.List;

public class BrokenApiExtractor {
    public static ExtractBrokenApiResult extract(File projectDir, List<Long> filteredErrorHashList) {
        if (!projectDir.isDirectory()) {
            throw new IllegalArgumentException("The input path is not a directory: " + projectDir.getAbsolutePath());
        }
        InputProjectContext projectContext = new InputProjectContext(projectDir);

        ExtractCompilationErrorResult compilationErrorResult = CompilationErrorExtractor.extract(projectDir, filteredErrorHashList);
        EnhancedMavenProjectCompilationAnalyzer projectCompilationAnalyzer = compilationErrorResult.getCompilationAnalyzer();

        FixTypeEnum fixTypeEnum = FixTypeEnum.getTypeById(projectContext.getFixType());
        BrokenApiTransformer brokenApiTransformer = new BrokenApiTransformer(projectCompilationAnalyzer, fixTypeEnum);
        List<BrokenApi> brokenApiList = brokenApiTransformer.getBrokenApiList();

        return new ExtractBrokenApiResult(brokenApiList, compilationErrorResult.getOldMavenProjectModel(),
                compilationErrorResult.getNewMavenProjectModel());
    }

    public static ExtractBrokenApiResult extract(String projectDirPath, List<Long> filteredErrorHashList) {
        return extract(FileUtil.file(projectDirPath), filteredErrorHashList);
    }
}

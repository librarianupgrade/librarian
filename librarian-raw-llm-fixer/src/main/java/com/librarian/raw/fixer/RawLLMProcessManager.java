package com.librarian.raw.fixer;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileWriter;
import cn.hutool.json.JSONUtil;
import com.github.difflib.algorithm.DiffException;
import com.librarian.ast.analyzer.CompilationErrorExtractor;
import com.librarian.ast.analyzer.ErrorResultDigester;
import com.librarian.ast.analyzer.domain.ErrorResult;
import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.brokenapi.analyzer.BrokenApiUsageExtractor;
import com.librarian.brokenapi.analyzer.result.ExtractBrokenApiUsageResult;
import com.librarian.codediff.viewer.CodeDiffPageGenerator;
import com.librarian.codediff.viewer.CodeFileDiff;
import com.librarian.common.input.InputContext;
import com.librarian.common.input.InputProjectContext;
import com.librarian.raw.fixer.fix.RawLLMFixProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class RawLLMProcessManager {
    private static final Logger log = LoggerFactory.getLogger(RawLLMProcessManager.class);
    private static final String EXISTING_BROKEN_API_FILE_NAME = "existing_broken_api_list.json";
    private static final String FIX_CODE_DIFF_FILE_NAME = "fix_diff.html";
    private static final String ERROR_LOG_FILE_NAME = "error.log";

    private final InputContext inputContext;

    public RawLLMProcessManager(InputContext inputContext) {
        if (inputContext == null) {
            throw new IllegalArgumentException("InputContext is required and cannot be null");
        }
        this.inputContext = inputContext;
    }

    // get the original error in the client project before upgrading the library
    public List<Long> getOriginalErrorHash() throws Exception {
        // write to the old pom file
        InputProjectContext projectContext = inputContext.getInputProjectContext();
        projectContext.writeOldPOM();

        List<ErrorResult> errorResults = CompilationErrorExtractor.extract(inputContext);

        List<Long> errorHashList = new ArrayList<>();
        for (ErrorResult errorResult : errorResults) {
            errorHashList.add(ErrorResultDigester.hashError(errorResult));
        }
        return errorHashList;
    }

    // get the broken api usage after upgrading the library
    public List<BrokenApiUsage> getBrokenApiUsageList() {
        File projectDir = inputContext.getProjectDir();
        ExtractBrokenApiUsageResult extractBrokenApiUsageResult = BrokenApiUsageExtractor.extract(projectDir);
        return extractBrokenApiUsageResult.getBrokenApiUsageList();
    }

    public void resolveError(Throwable e) {
        log.error("LibrarianFixError: ", e);
        PrintWriter printWriter = null;
        try {
            File cacheDir = inputContext.getCacheDir();
            File errorLogFile = FileUtil.file(cacheDir, ERROR_LOG_FILE_NAME);
            java.io.FileWriter fileWriter = new java.io.FileWriter(errorLogFile, true);
            printWriter = new PrintWriter(fileWriter);
            e.printStackTrace(printWriter);
        } catch (IOException ignored) {
        } finally {
            if (printWriter != null) printWriter.close();
        }
    }

    public void checkFinalProject() {
        List<BrokenApiUsage> brokenApiUsageList = this.getBrokenApiUsageList();
        if (brokenApiUsageList.isEmpty()) {
            log.info("Final Check: All Errors in Project are Fixed...");
            new FileWriter(FileUtil.file(inputContext.getCacheDir(), "success.log")).write("Success");
        } else {
            log.info("Final Check: There are still Errors in the project...");
            new FileWriter(FileUtil.file(inputContext.getCacheDir(), EXISTING_BROKEN_API_FILE_NAME)).write(JSONUtil.toJsonPrettyStr(brokenApiUsageList));
        }
    }


    public List<CodeFileDiff> startFixLoop(List<BrokenApiUsage> brokenApiUsageList) throws DiffException, IOException {
        log.info("Start Fix Loop...");
        // start use the raw llm to fix the errors in the project
        RawLLMFixProcessor processor = new RawLLMFixProcessor(inputContext.getCacheDir(), brokenApiUsageList);
        List<CodeFileDiff> codeFileDiffList = processor.startFixProcess();

        // save the code file changes to the HTML
        File outputFilePath = FileUtil.file(inputContext.getCacheDir(), FIX_CODE_DIFF_FILE_NAME);
        CodeDiffPageGenerator.generateDiffPage(codeFileDiffList, FileUtil.file(outputFilePath));
        return codeFileDiffList;
    }

    public void applyFixChange(List<CodeFileDiff> codeFileDiffList) {
        for (CodeFileDiff codeFileDiff : codeFileDiffList) {
            String codeFilePath = codeFileDiff.getCodeFilePath();
            new FileWriter(codeFilePath).write(codeFileDiff.getPosteriorCode());
        }
    }
}

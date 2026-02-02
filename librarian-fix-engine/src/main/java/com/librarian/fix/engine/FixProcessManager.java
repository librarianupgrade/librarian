package com.librarian.fix.engine;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileWriter;
import cn.hutool.core.lang.Pair;
import cn.hutool.json.JSONUtil;
import com.librarian.ast.analyzer.CompilationErrorExtractor;
import com.librarian.ast.analyzer.ErrorResultDigester;
import com.librarian.ast.analyzer.domain.ErrorResult;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.brokenapi.analyzer.BrokenApiUsageExtractor;
import com.librarian.brokenapi.analyzer.prioritization.BrokenApiContainer;
import com.librarian.brokenapi.analyzer.prioritization.BrokenApiPrioritizer;
import com.librarian.brokenapi.analyzer.result.ExtractBrokenApiUsageResult;
import com.librarian.common.input.InputContext;
import com.librarian.common.input.InputProjectContext;
import com.librarian.common.util.TimeUtil;
import com.librarian.fix.engine.fixer.LLMCodeFixer;
import com.librarian.fix.engine.llm.LLMFixModel;
import com.librarian.maven.dependency.module.MavenProjectModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.util.*;

import static com.librarian.common.global.GlobalVariable.*;

public class FixProcessManager {
    private static final Logger log = LoggerFactory.getLogger(FixProcessManager.class);
    private static final String FIX_BROKEN_API_USAGE_FILE_NAME = "fix_broken_api_usage_list.json";
    private static final String UNFIX_BROKEN_API_USAGE_FILE_NAME = "unfix_broken_api_usage_list.json";
    private static final String BROKEN_API_WITHOUT_FIX_HINT = "broken_api_without_fix_hint.json";
    private static final String EXISTING_BROKEN_API_FILE_NAME = "existing_broken_api_list.json";
    private static final String TIME_FILE_NAME = "time.json";
    private static final String FIX_CODE_DIFF_FILE_NAME = "fix_diff.html";
    private static final String ERROR_LOG_FILE_NAME = "error.log";

    private final InputContext inputContext;

    public FixProcessManager(InputContext inputContext) {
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

    // get the broken api usage after upgrading the library and project model
    public Pair<List<BrokenApiUsage>, MavenProjectModel> getBrokenApiUsageListAndProjectModel() {
        File projectDir = inputContext.getProjectDir();
        ExtractBrokenApiUsageResult extractBrokenApiUsageResult = BrokenApiUsageExtractor.extract(projectDir);
        return new Pair<>(extractBrokenApiUsageResult.getBrokenApiUsageList(), extractBrokenApiUsageResult.getOldMavenProjectModel());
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

    public void saveFixResultData(List<BrokenApi> fixedBrokenApiList, List<BrokenApi> unfixedBrokenApiList) {
        File cacheDir = inputContext.getCacheDir();
        File fixErrorFile = FileUtil.file(cacheDir, FIX_BROKEN_API_USAGE_FILE_NAME);
        File unfixErrorFile = FileUtil.file(cacheDir, UNFIX_BROKEN_API_USAGE_FILE_NAME);
        new FileWriter(fixErrorFile, Charset.defaultCharset()).write(JSONUtil.toJsonPrettyStr(fixedBrokenApiList));
        new FileWriter(unfixErrorFile, Charset.defaultCharset()).write(JSONUtil.toJsonPrettyStr(unfixedBrokenApiList));
    }

    public void saveFixChanges(FixFileProcessor fixFileProcessor) {
        if (fixFileProcessor != null) {
            File cacheDir = inputContext.getCacheDir();
            File fixDiffFile = FileUtil.file(cacheDir, FIX_CODE_DIFF_FILE_NAME);
            fixFileProcessor.generateFixDiff(fixDiffFile);
            fixFileProcessor.applyFixChange();
        }
    }

    public void saveBrokenApiWithoutFixHint() {
        File cacheDir = inputContext.getCacheDir();
        File brokenApiFile = FileUtil.file(cacheDir, BROKEN_API_WITHOUT_FIX_HINT);
        List<BrokenApiUsage> brokenApiListWithoutFixHint = LLMCodeFixer.brokenApiListWithoutFixHint;
        new FileWriter(brokenApiFile, Charset.defaultCharset()).write(JSONUtil.toJsonPrettyStr(brokenApiListWithoutFixHint));
    }

    public void saveConsumedTime() {
        Map<String, Long> consumedTimeMap = new HashMap<>();
        Long totalTime = ERROR_IDENTIFICATION_TIME + FIX_HINT_EXTRACTION_TIME + LLM_FIX_TIME;

        consumedTimeMap.put("error_identification_task", ERROR_IDENTIFICATION_TIME);
        consumedTimeMap.put("fix_hint_extraction_task", FIX_HINT_EXTRACTION_TIME);
        consumedTimeMap.put("llm_fix_task", LLM_FIX_TIME);
        consumedTimeMap.put("total_task", totalTime);

        File cacheDir = inputContext.getCacheDir();
        File timeFile = FileUtil.file(cacheDir, TIME_FILE_NAME);
        new FileWriter(timeFile, Charset.defaultCharset()).write(JSONUtil.toJsonPrettyStr(consumedTimeMap));
        log.info("Time taken for Error Identification: {}", TimeUtil.format(ERROR_IDENTIFICATION_TIME));
        log.info("Time taken for Fix Hint Extraction: {}", TimeUtil.format(FIX_HINT_EXTRACTION_TIME));
        log.info("Time taken for LLM Fix: {}", TimeUtil.format(LLM_FIX_TIME));
        log.info("Time taken for Entire Pipeline: {}", TimeUtil.format(totalTime));
    }

    public void checkFinalProject() {
        Pair<List<BrokenApiUsage>, MavenProjectModel> result = this.getBrokenApiUsageListAndProjectModel();
        List<BrokenApiUsage> brokenApiUsageList = result.getKey();
        if (brokenApiUsageList.isEmpty()) {
            log.info("Final Check: All Errors in Project are Fixed...");
            new FileWriter(FileUtil.file(inputContext.getCacheDir(), "success.log")).write("Success");
        } else {
            log.info("Final Check: There are still Errors in the project...");
            new FileWriter(FileUtil.file(inputContext.getCacheDir(), EXISTING_BROKEN_API_FILE_NAME)).write(JSONUtil.toJsonPrettyStr(brokenApiUsageList));
        }
    }


    public FixFileProcessor startFixLoop(List<BrokenApiUsage> brokenApiUsageList, MavenProjectModel projectModel,
                                         List<BrokenApi> fixedBrokenApiList, List<BrokenApi> unfixedBrokenApiList) {
        FixFileProcessor fixFileProcessor = new FixFileProcessor();

        InputProjectContext projectContext = new InputProjectContext(inputContext.getProjectDir());
        File rootDir = inputContext.getProjectDir();
        File projectDir = projectContext.getProjectRootDir();
        List<File> sourceDirectoryList = projectModel.getAllSourceDirectory();

        Set<BrokenApiUsage> hasTryFixedBrokenApiUsageSet = new HashSet<>();
        BrokenApiPrioritizer prioritizer = new BrokenApiPrioritizer(sourceDirectoryList, brokenApiUsageList);
        Queue<BrokenApiContainer> brokenApiContainerQueue = prioritizer.prioritize();

        BrokenApiUsage targetBrokenApiUsage;
        // start the fix loop
        while ((targetBrokenApiUsage = getTargetBrokenApiUsage(brokenApiContainerQueue, hasTryFixedBrokenApiUsageSet)) != null) {
            // start fix a single broken api usage
            LLMFixModel llmFixModel = new LLMFixModel();
            FixResult fixResult;
            FixFileProcessor clonedFixFileProcessor = fixFileProcessor.clone();
            try {
                fixResult = FixEngine.fix(clonedFixFileProcessor, llmFixModel, rootDir, projectDir, targetBrokenApiUsage, brokenApiUsageList,
                        inputContext, 0);

                if (fixResult.isFixed()) {
                    fixFileProcessor.setTempFixFileMap(clonedFixFileProcessor.getTempFixFileMap());
                    fixedBrokenApiList.add(targetBrokenApiUsage.getBrokenApi());
                    brokenApiUsageList = fixResult.getBrokenApiUsageList();
                    prioritizer = new BrokenApiPrioritizer(sourceDirectoryList, brokenApiUsageList);
                    brokenApiContainerQueue = prioritizer.prioritize();
                } else {
                    unfixedBrokenApiList.add(targetBrokenApiUsage.getBrokenApi());
                }
                hasTryFixedBrokenApiUsageSet.add(targetBrokenApiUsage);
            } catch (Throwable e) {
                resolveError(e);
                hasTryFixedBrokenApiUsageSet.add(targetBrokenApiUsage);
                unfixedBrokenApiList.add(targetBrokenApiUsage.getBrokenApi());
            }
        }

        return fixFileProcessor;
    }

    private BrokenApiUsage getTargetBrokenApiUsage(Queue<BrokenApiContainer> apiContainerQueue,
                                                   Set<BrokenApiUsage> hasTryFixedBrokenApiUsageSet) {
        if (apiContainerQueue.isEmpty()) return null;
        while (!apiContainerQueue.isEmpty()) {
            BrokenApiContainer brokenApiContainer = apiContainerQueue.poll();
            for (BrokenApiUsage brokenApiUsage : brokenApiContainer) {
                if (!hasTryFixedBrokenApiUsageSet.contains(brokenApiUsage)) return brokenApiUsage;
            }
        }
        return null;
    }
}

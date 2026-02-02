package com.librarian.raw.fixer.fix;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.io.file.FileReader;
import cn.hutool.core.io.file.FileWriter;
import cn.hutool.core.util.StrUtil;
import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.brokenapi.analyzer.locator.ErrorProblemLocation;
import com.librarian.codediff.viewer.CodeFileDiff;
import com.librarian.common.format.CodeFormatter;
import com.librarian.raw.fixer.llm.LibraryUpgradeEntity;
import com.librarian.raw.fixer.llm.RawLLMModel;
import com.librarian.raw.fixer.llm.RawPromptGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class RawLLMFixProcessor {
    private static final Logger log = LoggerFactory.getLogger(RawLLMFixProcessor.class);

    private static final String PROMPT_FILE_NAME = "prompt_{}_{}.txt";

    private static final String FIX_CODE_FILE_NAME = "fix_code_{}_{}.java.cache";

    private static Integer FIX_CODE_FILE_COUNT = 0;

    private final File cacheDir;

    private final List<BrokenApiUsage> brokenApiUsageList;

    private final Map<String, CodeFileDiff> codeFileDiffMap;

    public RawLLMFixProcessor(File cacheDir, List<BrokenApiUsage> brokenApiUsageList) {
        this.cacheDir = cacheDir;
        this.brokenApiUsageList = brokenApiUsageList;
        this.codeFileDiffMap = new HashMap<>();
    }

    public List<CodeFileDiff> startFixProcess() throws IOException {
        Map<String, List<BrokenApiUsage>> brokenApiPerFile = getBrokenApiPerFile();
        List<CodeFileDiff> codeFileDiffList = new ArrayList<>();

        for (Map.Entry<String, List<BrokenApiUsage>> entry : brokenApiPerFile.entrySet()) {
            // Fix each code file that contains errors one by one
            String filePath = entry.getKey();

            File codeFile = FileUtil.file(filePath);
            List<BrokenApiUsage> brokenApisInFile = entry.getValue();
            File fixCodeFile = fixSingleFile(codeFile, brokenApisInFile);

            // retrieve the CodeFileDiff
            String originalCode = new CodeFormatter(new FileReader(codeFile).readString()).startFormat();
            String fixCode = new CodeFormatter(new FileReader(fixCodeFile).readString()).startFormat();
            CodeFileDiff codeFileDiff = new CodeFileDiff(filePath, originalCode, fixCode);
            this.codeFileDiffMap.put(filePath, codeFileDiff);
            codeFileDiffList.add(codeFileDiff);
        }
        return codeFileDiffList;
    }

    private File fixSingleFile(File codeFile, List<BrokenApiUsage> brokenApisInFile) throws IOException {
        log.info("Start Fix File: {}", FileNameUtil.getName(codeFile));
        // first get the library upgrade entity list
        Set<LibraryUpgradeEntity> libraryUpgradeList = getLibraryUpgradeEntities(brokenApisInFile);

        // request the LLM to fix each code file
        RawPromptGenerator promptGenerator = new RawPromptGenerator(brokenApiUsageList, codeFile, libraryUpgradeList);
        String prompt = promptGenerator.generate();
        RawLLMModel rawLLMModel = new RawLLMModel();
        String fixCode = rawLLMModel.call(prompt);

        // save the fix code file
        FIX_CODE_FILE_COUNT += 1;
        String prefixFileName = FileNameUtil.getPrefix(codeFile.getAbsolutePath());
        savePromptFile(cacheDir, prefixFileName, FIX_CODE_FILE_COUNT, prompt);
        return saveFixCodeFile(cacheDir, prefixFileName, FIX_CODE_FILE_COUNT, fixCode);
    }

    private Set<LibraryUpgradeEntity> getLibraryUpgradeEntities(List<BrokenApiUsage> brokenApisInFile) {
        Set<LibraryUpgradeEntity> libraryUpgradeList = new HashSet<>();
        for (BrokenApiUsage brokenApiUsage : brokenApisInFile) {
            ErrorProblemLocation errorProblemLocation = brokenApiUsage.getBrokenApi().getErrorProblemLocation();
            if (errorProblemLocation != null) {
                LibraryUpgradeEntity libraryUpgradeEntity = new LibraryUpgradeEntity();
                libraryUpgradeEntity.setGroupId(errorProblemLocation.getGroupId());
                libraryUpgradeEntity.setArtifactId(errorProblemLocation.getArtifactId());
                libraryUpgradeEntity.setOriginalVersion(errorProblemLocation.getOldVersion());
                libraryUpgradeEntity.setUpgradedVersion(errorProblemLocation.getNewVersion());
                libraryUpgradeList.add(libraryUpgradeEntity);
            }
        }
        return libraryUpgradeList;
    }

    private Map<String, List<BrokenApiUsage>> getBrokenApiPerFile() {
        Map<String, List<BrokenApiUsage>> brokenApiPerFileMap = new HashMap<>();
        for (BrokenApiUsage brokenApiUsage : brokenApiUsageList) {
            String filePath = brokenApiUsage.getBrokenApi().getFilePath();
            List<BrokenApiUsage> brokenApisInFile = brokenApiPerFileMap.getOrDefault(filePath, new ArrayList<>());
            brokenApisInFile.add(brokenApiUsage);
            brokenApiPerFileMap.put(filePath, brokenApisInFile);
        }
        return brokenApiPerFileMap;
    }


    public List<CodeFileDiff> getCodeChanges() {
        List<CodeFileDiff> codeFileDiffList = new ArrayList<>();
        codeFileDiffMap.forEach((filePath, codeFileDiff) -> codeFileDiffList.add(codeFileDiff));
        return codeFileDiffList;
    }

    private static File savePromptFile(File cacheDir, String prefixFileName, Integer fileId, String prompt) {
        File rootDir = FileUtil.file(cacheDir, "prompt_files");
        File promptFile = FileUtil.file(rootDir, StrUtil.format(PROMPT_FILE_NAME, prefixFileName, fileId));
        return new FileWriter(promptFile).write(prompt);
    }

    private static File saveFixCodeFile(File cacheDir, String prefixFileName, Integer fileId, String fixCode) {
        File rootDir = FileUtil.file(cacheDir, "llm_fix_files");
        File llmCodeFile = FileUtil.file(rootDir, StrUtil.format(FIX_CODE_FILE_NAME, prefixFileName, fileId));
        return new FileWriter(llmCodeFile).write(new CodeFormatter(fixCode).startFormat());
    }
}

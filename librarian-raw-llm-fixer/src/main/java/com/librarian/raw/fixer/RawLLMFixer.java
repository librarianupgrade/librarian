package com.librarian.raw.fixer;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileWriter;
import cn.hutool.json.JSONUtil;
import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.codediff.viewer.CodeFileDiff;
import com.librarian.common.config.GlobalConfig;
import com.librarian.common.input.InputContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.List;

public class RawLLMFixer {
    private static final Logger log = LoggerFactory.getLogger(RawLLMFixer.class);
    private static final String INITIAL_ERROR_FILE_NAME = "initial_error.json";

    public RawLLMFixer() {

    }

    public void run(InputContext inputContext) {
        log.info("Raw LLM Fixer Start to Run...");
        RawLLMProcessManager processManager = new RawLLMProcessManager(inputContext);

        try {
            // extract the initial errors in the client project after upgrading the library
            List<Long> originalErrorHash = processManager.getOriginalErrorHash();
            GlobalConfig.setFilteredErrorHashList(originalErrorHash);

            List<BrokenApiUsage> brokenApiUsageList = processManager.getBrokenApiUsageList();
            // write the initial errors to file
            File cacheDir = inputContext.getCacheDir();
            FileWriter fileWriter = new FileWriter(FileUtil.file(cacheDir, INITIAL_ERROR_FILE_NAME));
            fileWriter.write(JSONUtil.toJsonPrettyStr(brokenApiUsageList));

            if (inputContext.isSkipFix()) {
                log.info("Raw LLM Fixer Skip the Fixing Process...");
                System.exit(0);
            }

            List<CodeFileDiff> codeFileDiffList = processManager.startFixLoop(brokenApiUsageList);
            processManager.applyFixChange(codeFileDiffList);
        } catch (Throwable e) {
            processManager.resolveError(e);
        } finally {
            // finally check the fixed project
            processManager.checkFinalProject();
        }
        System.exit(0);
    }
}

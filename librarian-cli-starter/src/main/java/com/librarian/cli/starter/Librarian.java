package com.librarian.cli.starter;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileWriter;
import cn.hutool.core.lang.Pair;
import cn.hutool.json.JSONUtil;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.common.config.GlobalConfig;
import com.librarian.common.input.InputContext;
import com.librarian.fix.engine.FixFileProcessor;
import com.librarian.fix.engine.FixProcessManager;
import com.librarian.maven.dependency.module.MavenProjectModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static com.librarian.common.global.GlobalVariable.ERROR_IDENTIFICATION_TIME;

public class Librarian {
    private static final Logger log = LoggerFactory.getLogger(Librarian.class);
    private static final String INITIAL_ERROR_FILE_NAME = "initial_errors.json";

    public Librarian() {

    }

    public void run(InputContext inputContext) {
        log.info("Librarian Start to Run...");
        FixProcessManager processManager = new FixProcessManager(inputContext);

        List<BrokenApi> fixedBrokenApiList = new ArrayList<>();
        List<BrokenApi> unfixedBrokenApiList = new ArrayList<>();
        FixFileProcessor fixFileProcessor = null;

        try {
            // calculate the error identification time
            long start = System.nanoTime();

            // extract the initial errors in the client project after upgrading the library
            List<Long> originalErrorHash = processManager.getOriginalErrorHash();
            GlobalConfig.setFilteredErrorHashList(originalErrorHash);

            // extract the broken API usage list and the project model
            Pair<List<BrokenApiUsage>, MavenProjectModel> result = processManager.getBrokenApiUsageListAndProjectModel();
            List<BrokenApiUsage> brokenApiUsageList = result.getKey();
            MavenProjectModel projectModel = result.getValue();

            // write the initial errors to file
            File cacheDir = inputContext.getCacheDir();
            FileWriter fileWriter = new FileWriter(FileUtil.file(cacheDir, INITIAL_ERROR_FILE_NAME));
            fileWriter.write(JSONUtil.toJsonPrettyStr(brokenApiUsageList));

            ERROR_IDENTIFICATION_TIME += System.nanoTime() - start;

            if (inputContext.isSkipFix()) {
                log.info("Librarian Skip the Fixing Process...");
                System.exit(0);
            }

            fixFileProcessor = processManager.startFixLoop(brokenApiUsageList, projectModel, fixedBrokenApiList, unfixedBrokenApiList);
        } catch (Throwable e) {
            processManager.resolveError(e);
        } finally {
            // save the fixed broken API and unfixed broken API
            processManager.saveFixResultData(fixedBrokenApiList, unfixedBrokenApiList);

            // save the fix result (i.e., fix patch)
            processManager.saveFixChanges(fixFileProcessor);

            // save the broken API without fix hint
            processManager.saveBrokenApiWithoutFixHint();

            // save the time consumed by each module
            processManager.saveConsumedTime();

            // finally check the fixed project
            processManager.checkFinalProject();
        }
        System.exit(0);
    }
}

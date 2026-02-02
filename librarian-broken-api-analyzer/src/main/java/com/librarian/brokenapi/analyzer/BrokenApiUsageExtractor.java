package com.librarian.brokenapi.analyzer;

import cn.hutool.core.io.FileUtil;
import com.librarian.brokenapi.analyzer.result.ExtractBrokenApiResult;
import com.librarian.brokenapi.analyzer.result.ExtractBrokenApiUsageResult;
import com.librarian.common.config.GlobalConfig;
import org.eclipse.jface.text.BadLocationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class BrokenApiUsageExtractor {
    private static final Logger log = LoggerFactory.getLogger(BrokenApiExtractor.class);

    public static ExtractBrokenApiUsageResult extract(File projectDir) {
        log.info("Start Extract Broken API Usage in the Project...");

        List<Long> filteredErrorHashList = GlobalConfig.getFilteredErrorHashList();
        ExtractBrokenApiResult extractBrokenApiResult = BrokenApiExtractor.extract(projectDir, filteredErrorHashList);
        List<BrokenApi> brokenApiList = extractBrokenApiResult.getBrokenApiList();
        List<BrokenApiUsage> brokenApiUsageList = new ArrayList<>();
        for (BrokenApi brokenApi : brokenApiList) {
            BrokenApiUsage brokenApiUsage = null;
            try {
                brokenApiUsage = BrokenApiUsage.extractFromBrokenApi(brokenApi);
            } catch (BadLocationException e) {
                log.error("BrokenAPIUsageExtractionError: ", e);
                continue;
            }
            brokenApiUsageList.add(brokenApiUsage);
        }
        return new ExtractBrokenApiUsageResult(brokenApiUsageList, extractBrokenApiResult.getOldMavenProjectModel(),
                extractBrokenApiResult.getNewMavenProjectModel());
    }

    public static ExtractBrokenApiUsageResult extract(String projectDirPath) {
        return extract(FileUtil.file(projectDirPath));
    }
}

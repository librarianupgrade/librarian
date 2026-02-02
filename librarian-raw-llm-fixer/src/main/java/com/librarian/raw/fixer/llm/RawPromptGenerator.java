package com.librarian.raw.fixer.llm;

import cn.hutool.core.io.file.FileReader;
import cn.hutool.core.io.resource.ClassPathResource;
import cn.hutool.core.util.StrUtil;
import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.common.util.IOUtil;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class RawPromptGenerator {

    private static final String TEMPLATE_FILE_NAME = "fix_code_template.txt";

    private static final String LIBRARY_UPGRADE_TEMPLATE = "{}: the library {} has migrated from version {} to version {}";

    private static final String COMPILATION_ERROR_TEMPLATE = "{}: Compilation Error(Line Number: {}, Type: {}, Message: {}, Error Statement: {})";

    private final List<BrokenApiUsage> brokenApiUsageList;

    private final File codeFile;

    private final Set<LibraryUpgradeEntity> libraryUpgradeSet;

    public RawPromptGenerator(List<BrokenApiUsage> brokenApiUsageList, File codeFile, Set<LibraryUpgradeEntity> libraryUpgradeSet) {
        this.brokenApiUsageList = brokenApiUsageList;
        this.codeFile = codeFile;
        this.libraryUpgradeSet = libraryUpgradeSet;
    }

    public String generate() throws IOException {
        InputStream inputStream = new ClassPathResource(TEMPLATE_FILE_NAME).getStream();
        String template = IOUtil.readString(inputStream);

        // get the library upgrade information
        String libraryUpgradeText = check(getLibraryUpgradeText());

        // get the compilation error information
        String compilationErrorText = check(getCompilationErrorText());

        // get the java code file
        String sourceCode = new FileReader(codeFile).readString();

        return StrUtil.format(template, libraryUpgradeText, sourceCode, compilationErrorText);
    }

    private String getLibraryUpgradeText() {
        List<String> informationList = new ArrayList<>();
        int id = 0;
        for (LibraryUpgradeEntity libraryUpgradeEntity : this.libraryUpgradeSet) {
            id += 1;
            String libraryName = check(libraryUpgradeEntity.getLibraryName());
            String originalVersion = check(libraryUpgradeEntity.getOriginalVersion());
            String upgradedVersion = check(libraryUpgradeEntity.getUpgradedVersion());
            String information = StrUtil.format(LIBRARY_UPGRADE_TEMPLATE, id, libraryName, originalVersion, upgradedVersion);
            informationList.add(information);
        }
        return String.join(" ", informationList);
    }

    private String getCompilationErrorText() {
        List<String> informationList = new ArrayList<>();
        int id = 0;
        for (BrokenApiUsage brokenApiUsage : brokenApiUsageList) {
            id += 1;
            Integer errorLineNumber = brokenApiUsage.getBrokenApi().getErrorLineNumber();
            String errorType = check(brokenApiUsage.getBrokenApi().getErrorType());
            String errorMessage = check(brokenApiUsage.getBrokenApi().getErrorMessage());
            String brokenStatement = check(brokenApiUsage.getBrokenStatement());
            String information = StrUtil.format(COMPILATION_ERROR_TEMPLATE, id, errorLineNumber, errorType, errorMessage, brokenStatement);
            informationList.add(information);
        }
        return String.join(" ", informationList);
    }

    private String check(String originalString) {
        if (StrUtil.isEmpty(originalString)) return "None";
        else return originalString;
    }
}

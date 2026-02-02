package com.librarian.ast.analyzer;

import cn.hutool.core.io.FileUtil;
import com.librarian.ast.analyzer.domain.ErrorResult;
import com.librarian.ast.analyzer.enums.JDKVersionEnum;
import com.librarian.ast.analyzer.result.ExtractCompilationErrorResult;
import com.librarian.common.config.GlobalConfig;
import com.librarian.common.input.InputContext;
import com.librarian.common.input.InputProjectContext;
import com.librarian.maven.dependency.DependencyTreeResolver;
import com.librarian.maven.dependency.module.MavenProjectModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.List;
import java.util.Map;

public class CompilationErrorExtractor {
    private static final Logger log = LoggerFactory.getLogger(CompilationErrorExtractor.class);

    public static List<ErrorResult> extract(InputContext inputContext) throws Exception {
        InputProjectContext projectContext = inputContext.getInputProjectContext();

        MavenProjectCompilationAnalyzer analyzer = new MavenProjectCompilationAnalyzer(projectContext.getProjectRootDir(),
                JDKVersionEnum.getJDKVersion(inputContext.getInputProjectContext().getJdkVersion()));
        return analyzer.getErrorResults();
    }

    public static ExtractCompilationErrorResult extract(String projectDir, List<Long> filteredErrorHashList) {
        return extract(FileUtil.file(projectDir), filteredErrorHashList);
    }

    public static ExtractCompilationErrorResult extract(File projectDir, List<Long> filteredErrorHashList) {
        if (!projectDir.isDirectory()) {
            throw new IllegalArgumentException("The input path is not a directory: " + projectDir.getAbsolutePath());
        }

        InputProjectContext projectContext = new InputProjectContext(projectDir);

        projectContext.writeOldPOM();
        MavenProjectModel oldProjectModel = null;
        try {
            oldProjectModel = new MavenProjectModel(projectContext.getProjectRootDir(),
                    GlobalConfig.BEFORE_UPGRADE_CLASSPATH_FILE_NAME, GlobalConfig.BEFORE_UPGRADE_DEPENDENCY_TREE_FILE_NAME);
        } catch (Exception e) {
            log.error("OldMavenProjectModelResolverFail: ", e);
            throw new RuntimeException(e);
        }

        // Process New POM File
        projectContext.writeNewPOM();
        MavenProjectModel newProjectModule = null;
        try {
            newProjectModule = new MavenProjectModel(projectContext.getProjectRootDir(),
                    GlobalConfig.AFTER_UPGRADE_CLASSPATH_FILE_NAME, GlobalConfig.AFTER_UPGRADE_DEPENDENCY_TREE_FILE_NAME);
        } catch (Exception e) {
            log.error("NewMavenProjectModelResolverFail: ", e);
            throw new RuntimeException(e);
        }

        // Generate Compilation Analyzer
        JDKVersionEnum jdkVersion = JDKVersionEnum.getJDKVersion(projectContext.getJdkVersion());
        EnhancedMavenProjectCompilationAnalyzer projectCompilationAnalyzer =
                new EnhancedMavenProjectCompilationAnalyzer(oldProjectModel, newProjectModule, jdkVersion, filteredErrorHashList);
        Map<String, DependencyTreeResolver> moduleDependencyMap = oldProjectModel.getModuleDependencyMap();

        List<ErrorResult> errorResultList = projectCompilationAnalyzer.getErrorResults();
        for (ErrorResult errorResult : errorResultList) {
            String moduleName = errorResult.getModuleName();
            if (!moduleDependencyMap.containsKey(moduleName)) {
                throw new RuntimeException("Module '" + moduleName + "' not found in moduleDependencyMap.");
            }
        }

        return new ExtractCompilationErrorResult(projectCompilationAnalyzer, errorResultList, oldProjectModel, newProjectModule);
    }
}

package com.librarian.cli.starter;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.resource.ClassPathResource;
import com.librarian.cli.starter.config.ConfigProperty;
import com.librarian.common.config.GlobalConfig;
import com.librarian.common.input.InputContext;
import com.librarian.common.input.InputProjectContext;
import com.librarian.common.util.CopyUtil;
import com.librarian.common.util.IOUtil;
import org.apache.commons.cli.*;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

public class LibrarianApplication {
    private static final Logger log = LoggerFactory.getLogger(LibrarianApplication.class);

    private static final String PROJECT_ROOT_DIR_KEY = "p";

    private static final String LOCAL_COMMAND_KEY = "l";

    private static final String SKIP_FIX_COMMAND_KEY = "skipFix";

    private static final Librarian librarian = new Librarian();

    public static void main(String[] args) {
        startRun();
        InputContext inputContext = parseArgs(args);
        librarian.run(inputContext);
    }

    private static void startRun() {
        InputStream bannerStream = new ClassPathResource(GlobalConfig.BannerName).getStream();
        try {
            String bannerText = IOUtil.readString(bannerStream);
            System.out.println(bannerText);
        } catch (IOException ignored) {
        }
    }

    private static InputContext parseArgs(String[] args) {
        log.info("The input args: {}", Arrays.toString(args));

        Options options = new Options();
        options.addOption(new Option(PROJECT_ROOT_DIR_KEY, true, "Specify the project root directory (e.g. /path/to/my-project)"));
        options.addOption(new Option(LOCAL_COMMAND_KEY, false, "Run in local project directory; do not copy the project to fixspace"));
        options.addOption(new Option(SKIP_FIX_COMMAND_KEY, false, "Skip the fix process"));

        CommandLineParser parser = new DefaultParser();
        CommandLine commandLine = null;
        try {
            commandLine = parser.parse(options, args);
        } catch (ParseException e) {
            HelpFormatter formatter = new HelpFormatter();
            formatter.printHelp("java -jar librarian-cli-starter-1.0-SNAPSHOT.jar -p <project directory> [-l] [-skipFix]", options);
            System.exit(1);
        }

        String projectPath = commandLine.getOptionValue(PROJECT_ROOT_DIR_KEY);

        File projectDir = FileUtil.file(projectPath);
        if (projectDir == null || !projectDir.isDirectory()) {
            throw new IllegalArgumentException("The input path is not a directory: " + projectDir);
        }

        ConfigProperty configProperty = new ConfigProperty();

        String fixSpaceDirPath = configProperty.getFixSpaceDirPath();
        File fixSpaceDir = FileUtil.file(fixSpaceDirPath);
        if (StringUtils.isEmpty(fixSpaceDirPath)) {
            fixSpaceDir = GlobalConfig.DefaultFixSpace;
        }

        // prepare environment
        boolean local = commandLine.hasOption(LOCAL_COMMAND_KEY);
        projectDir = prepareEnv(projectDir, fixSpaceDir, local);

        // generate input context
        InputContext inputContext = new InputContext();
        inputContext.setProjectDir(projectDir);
        inputContext.setFixSpaceDir(fixSpaceDir);
        inputContext.setLocal(local);
        inputContext.setSkipFix(commandLine.hasOption(SKIP_FIX_COMMAND_KEY));

        // fix hint configuration
        inputContext.setIncludeUsageChange(configProperty.getIncludeUsageChange());
        inputContext.setIncludeJavadoc(configProperty.getIncludeJavadoc());
        inputContext.setIncludeSignatureChange(configProperty.getIncludeSignatureChange());
        inputContext.setIncludeSlicing(configProperty.getIncludeSlicing());
        inputContext.setIncludeRefine(configProperty.getIncludeRefine());

        File cacheDir = FileUtil.file(projectDir.getAbsolutePath(), GlobalConfig.CacheDirName);
        inputContext.setCacheDir(cacheDir);

        // llm access token
        inputContext.setAccessToken(configProperty.getLLMAccessToken());

        // library database dir
        inputContext.setLibraryDatabaseDir(FileUtil.file(configProperty.getLibraryDatabasePath()));

        // llm max retry count
        inputContext.setMaxRetryCount(configProperty.getMaxRetryCount());

        // input project context
        InputProjectContext inputProjectContext = new InputProjectContext(projectDir);
        inputContext.setInputProjectContext(inputProjectContext);

        return inputContext;
    }

    // prepare the environment
    private static File prepareEnv(File projectDir, File fixSpaceDir, boolean local) {
        if (local) return projectDir;
        String projectName = projectDir.getName();
        File destDir = FileUtil.file(fixSpaceDir.getAbsolutePath(), projectName);
        // first, delete all relevant files
        FileUtil.del(destDir);
        // then, copy files to workspace
        CopyUtil.copyDirectory(projectDir, destDir);
        return destDir;
    }

}

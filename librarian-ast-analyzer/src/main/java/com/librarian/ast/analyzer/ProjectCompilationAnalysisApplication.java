package com.librarian.ast.analyzer;

import com.librarian.ast.analyzer.domain.ErrorResult;
import com.librarian.ast.analyzer.enums.JDKVersionEnum;
import org.apache.commons.cli.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public class ProjectCompilationAnalysisApplication {
    private static final String PROJECT_ROOT_DIR_KEY = "p";
    private static final Logger log = LoggerFactory.getLogger(ProjectCompilationAnalysisApplication.class);

    public static void main(String[] args) throws Exception {
        log.info("The input args: {}", Arrays.toString(args));
        Options options = new Options();
        options.addOption(new Option(PROJECT_ROOT_DIR_KEY, true, "Specify the project root directory (e.g. /path/to/my-project)"));

        CommandLineParser parser = new DefaultParser();
        CommandLine commandLine = null;
        try {
            commandLine = parser.parse(options, args);
        } catch (ParseException e) {
            HelpFormatter formatter = new HelpFormatter();
            formatter.printHelp("java -jar librarian-ast-analyzer-1.0-SNAPSHOT.jar -p <project directory>", options);
            System.exit(1);
        }
        String projectPath = commandLine.getOptionValue(PROJECT_ROOT_DIR_KEY);
        if (projectPath == null) {
            throw new IllegalArgumentException("The project path is null.");
        }
        MavenProjectCompilationAnalyzer analyzer = new MavenProjectCompilationAnalyzer(projectPath, JDKVersionEnum.JDK_1_8);
        for (ErrorResult errorResult : analyzer.getErrorResults()) {
            System.out.println(errorResult);
        }
    }
}

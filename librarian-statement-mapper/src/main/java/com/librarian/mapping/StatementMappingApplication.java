package com.librarian.mapping;

import org.apache.commons.cli.*;
import java.io.File;
import java.nio.charset.Charset;
import java.util.List;

public class StatementMappingApplication {

    private static Options buildOptions() {
        Options options = new Options();

        options.addOption(Option.builder()
                .longOpt("src")
                .hasArg()
                .argName("file")
                .required(true)
                .desc("Path to the old Java file")
                .build());

        options.addOption(Option.builder()
                .longOpt("dst")
                .hasArg()
                .argName("file")
                .required(true)
                .desc("Path to the new Java file")
                .build());

        options.addOption(Option.builder("o")
                .longOpt("output")
                .hasArg()
                .argName("file")
                .required(false)
                .desc("Output CSV path (default: stdout)")
                .build());

        options.addOption(Option.builder()
                .longOpt("charset")
                .hasArg()
                .argName("name")
                .required(false)
                .desc("File encoding (default: UTF-8)")
                .build());

        // Default behavior matches your original code: ignore comments = true.
        options.addOption(Option.builder()
                .longOpt("ignore-comments")
                .required(false)
                .desc("Ignore comments and trailing // comments when computing similarity (default: on)")
                .build());

        // Optional convenience: explicitly disable ignoring comments.
        options.addOption(Option.builder()
                .longOpt("no-ignore-comments")
                .required(false)
                .desc("Do not ignore comments (overrides the default)")
                .build());

        options.addOption(Option.builder("h")
                .longOpt("help")
                .required(false)
                .desc("Show help")
                .build());

        return options;
    }

    private static void printHelp(Options options) {
        String header = "Map each line in an old Java source file to the corresponding line in the new file using GumTree+JDT; fall back when mapping is not possible.\n\n";
        String footer = "\nExample:\n" +
                "  java -jar target/line-mapper-1.0.0.jar \\\n" +
                "    --src /path/to/old_java_code_file.java \\\n" +
                "    --dst /path/new_java_code_file.java \\\n" +
                "    -o mapping.csv \\\n" +
                "    --charset UTF-8 \\\n" +
                "    --ignore-comments\n";
        HelpFormatter formatter = new HelpFormatter();
        formatter.setWidth(100);
        formatter.printHelp("java-line-mapper", header, options, footer, true);
    }

    public static void main(String[] args) {
        Options options = buildOptions();
        CommandLineParser parser = new DefaultParser();
        CommandLine cmd;

        try {
            // Pre-check help to show usage even if required options are missing.
            for (String a : args) {
                if ("-h".equals(a) || "--help".equals(a)) {
                    printHelp(options);
                    return;
                }
            }
            cmd = parser.parse(options, args);
        } catch (MissingOptionException | MissingArgumentException e) {
            System.err.println("[ERROR] " + e.getMessage());
            printHelp(options);
            System.exit(1);
            return;
        } catch (ParseException e) {
            System.err.println("[ERROR] Failed to parse arguments: " + e.getMessage());
            printHelp(options);
            System.exit(1);
            return;
        }

        File src = new File(cmd.getOptionValue("src"));
        File dst = new File(cmd.getOptionValue("dst"));
        File out = cmd.hasOption("output") ? new File(cmd.getOptionValue("output")) : null;
        String charsetName = cmd.getOptionValue("charset", "UTF-8");

        try {
            Charset cs = Charset.forName(charsetName);
            LineMappingResult lineMappingResult =
                    StatementLineMapper.compute(src, dst);

            List<MappingEntry> entries = lineMappingResult.getMapEntries();

            StringBuilder sb = new StringBuilder();
            sb.append("srcLine,dstLine,reason,nodeType,confidence,srcText\n");

            List<String> srcLines = StatementMappingHelper.readLines(src.toPath(), cs);
            for (MappingEntry e : entries) {
                String srcText = e.getSrcLine() <= srcLines.size()
                        ? srcLines.get(e.getSrcLine() - 1).strip()
                        : "";
                sb.append(e.getSrcLine()).append(',')
                        .append(e.getDstLine()).append(',')
                        .append(e.getReason()).append(',')
                        .append(StatementMappingHelper.csvEscape(e.getNodeType())).append(',')
                        .append(String.format(java.util.Locale.ROOT, "%.2f", e.getConfidence())).append(',')
                        .append(StatementMappingHelper.csvEscape(srcText)).append('\n');
            }

            if (out == null) {
                System.out.print(sb.toString());
            } else {
                java.nio.file.Files.writeString(out.toPath(), sb.toString());
            }
        } catch (Exception e) {
            System.err.println("[ERROR] " + e.getMessage());
            System.exit(1);
        }
    }
}

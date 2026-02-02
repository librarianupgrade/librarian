package com.librarian.fix.engine.fixer;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.io.file.FileReader;
import cn.hutool.core.io.file.FileWriter;
import cn.hutool.core.util.StrUtil;
import com.librarian.brokenapi.analyzer.*;
import com.librarian.brokenapi.analyzer.locator.ErrorProblemLocation;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.format.CodeFormatter;
import com.librarian.common.input.InputContext;
import com.librarian.common.util.CodeMappingUtil;
import com.librarian.common.util.JDTUtil;
import com.librarian.fix.engine.FixEngine;
import com.librarian.fix.engine.FixFileProcessor;
import com.librarian.fix.engine.FixResult;
import com.librarian.fix.engine.check.PatchChecker;
import com.librarian.fix.engine.enums.FixProcessEnum;
import com.librarian.fix.engine.llm.CodeElementMapper;
import com.librarian.fix.engine.llm.FixPromptGenerator;
import com.librarian.fix.engine.llm.LLMFixModel;
import com.librarian.fix.engine.llm.LLMFixResult;
import com.librarian.fix.engine.visitor.CodeMergeVisitor;
import com.librarian.hint.extraction.FixHint;
import com.librarian.hint.extraction.JavaDocHint;
import com.librarian.hint.extraction.MigrationCaseHint;
import com.librarian.hint.extraction.javadoc.JavadocFixHintProcessor;
import com.librarian.hint.extraction.slicing.CodeSlicer;
import com.librarian.hint.extraction.slicing.SlicingFactory;
import com.librarian.hint.extraction.slicing.SlicingResult;
import com.librarian.hint.extraction.sourcecode.SourceCodeFixHintProcessor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.Document;
import org.eclipse.text.edits.TextEdit;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.librarian.common.global.GlobalVariable.*;

@Slf4j
public class LLMCodeFixer extends CodeFixer {

    public static final List<BrokenApiUsage> brokenApiListWithoutFixHint = new ArrayList<>();

    private static Integer TOTAL_FIX_ROUND = 0;

    private static final Integer MAX_ADDED_NUMBER = 5;

    private static final Integer MAX_FIX_DEPTH = 3;

    private static final String CODE_IN_PROMPT_FILE_NAME = "code_in_prompt_{}_{}.java.cache";

    private static final String PROMPT_FILE_NAME = "prompt_{}_{}.txt";

    private static final String LLM_CODE_FILE_NAME = "llm_code_{}_{}.java.cache";

    private static final String FIX_CODE_FILE_NAME = "fix_code_{}_{}.java.cache";

    @Override
    public FixResult fix(FixFileProcessor fixFileProcessor, LLMFixModel llmFixModel, File rootDir, File projectDir,
                         BrokenApiUsage brokenApiUsage, List<BrokenApiUsage> brokenApiUsageList,
                         InputContext inputContext, int fixDepth) {
        if (fixDepth > MAX_FIX_DEPTH) {
            return FixResult.builder().fixStatus(false).fixType(FixProcessEnum.NOT_FIXED)
                    .brokenApiUsageList(brokenApiUsageList).addedBrokenApiUsageList(Collections.emptyList()).build();
        }

        File libraryDatabaseDir = inputContext.getLibraryDatabaseDir();
        Integer maxRetryCount = inputContext.getMaxRetryCount();
        File cacheDir = inputContext.getCacheDir();

        ApiSignature apiSignature = brokenApiUsage.getApiSignature();

        BrokenApi brokenApi = brokenApiUsage.getBrokenApi();
        ModuleLocation moduleLocation = brokenApi.getModuleLocation();
        File codeFile = brokenApi.getCodeFile();

        File clientJarFile;
        if (brokenApi.isUnderSourceDirectory()) {
            clientJarFile = moduleLocation.getSourceOutputDirectory();
        } else {
            clientJarFile = moduleLocation.getTestcaseOutputDirectory();
        }

        if (!FileUtil.exist(clientJarFile)) {
            throw new RuntimeException("The client jar file is not exist");
        }

        // calculate the fix hint extraction time
        long timestamp = System.nanoTime();

        // client project slicing
        // init the slicing environment
        File processedCodeFile = fixFileProcessor.getFile(codeFile);
        extractClientUsage(processedCodeFile, brokenApiUsage, clientJarFile, codeFile, inputContext);

        // copy the error java code file and code in prompt file
        saveOriginalErrorJavaFile(cacheDir, processedCodeFile);
        File codeInPromptFile = saveCodeInPromptFile(cacheDir, processedCodeFile, brokenApiUsage.getBrokenContent());

        ErrorProblemLocation errorProblemLocation = brokenApi.getErrorProblemLocation();

        // get fix hint in migration case (including broken API mapping and broken API caller mapping)
        MigrationCaseHint migrationCaseHint;
        if (apiSignature != null && isValidErrorProblemLocation(errorProblemLocation) && inputContext.isIncludeUsageChange()) {
            migrationCaseHint = retrieveApiUsageChangeHit(brokenApiUsage, libraryDatabaseDir, cacheDir, inputContext);
        } else {
            migrationCaseHint = MigrationCaseHint.emptyInstance();
        }

        // get fix hint in javadoc
        JavaDocHint javaDocHint;
        if (apiSignature != null && isValidErrorProblemLocation(errorProblemLocation) && inputContext.isIncludeJavadoc()) {
            javaDocHint = retrieveJavaDocHint(brokenApiUsage, libraryDatabaseDir);
        } else {
            javaDocHint = JavaDocHint.emptyInstance();
        }

        FixHint fixHint = new FixHint(javaDocHint, migrationCaseHint);

        // record the broken api usage without the fix hint
        if (fixDepth == 0 && fixHint.isEmpty()) {
            brokenApiListWithoutFixHint.add(brokenApiUsage);
        }
        FIX_HINT_EXTRACTION_TIME += System.nanoTime() - timestamp;


        int fixRound = 0;
        FixPromptGenerator fixPromptGenerator = new FixPromptGenerator(brokenApiUsage, fixHint, inputContext.isIncludeSignatureChange());
        FixResult fixResult;
        FixFileProcessor clonedFixFileProcessor = fixFileProcessor.clone();

        while (fixRound < maxRetryCount) {
            fixRound += 1;
            TOTAL_FIX_ROUND += 1;

            timestamp = System.nanoTime();
            // request the LLM
            LLMFixResult llmFixResult = callLLM(llmFixModel, fixPromptGenerator, brokenApiUsage, cacheDir);
            String fixCode = llmFixResult.getLlmCode();

            if (StrUtil.isEmptyOrUndefined(fixCode)) {
                log.error("The answer of the LLM is Empty!");
                continue;
            }

            File llmCodeFile = llmFixResult.getLlmCodeFile();

            // merge previous code file with llm code file
            File fixCodeFile = mergeToFile(brokenApiUsage, clonedFixFileProcessor.getFile(codeFile.getAbsolutePath()), codeInPromptFile,
                    llmCodeFile, cacheDir, FileNameUtil.getPrefix(codeFile));
            LLM_FIX_TIME += System.nanoTime() - timestamp;

            // check the fix result
            fixResult = checkFixResult(clonedFixFileProcessor, rootDir, brokenApiUsage, brokenApiUsageList, fixCodeFile, codeFile, cacheDir);
            if (fixResult.isFixed()) {
                if (fixCodeFile != null) {
                    clonedFixFileProcessor.addFixFile(codeFile.getAbsolutePath(), fixCodeFile);
                }

                List<BrokenApiUsage> currentBrokenApiUsageList = fixResult.getBrokenApiUsageList();
                List<BrokenApiUsage> addedBrokenApiUsageList = fixResult.getAddedBrokenApiUsageList();

                boolean fixSuccessStatus = false;
                if (CollUtil.isNotEmpty(addedBrokenApiUsageList)) {
                    // if it has newly added broken API usage
                    if (addedBrokenApiUsageList.size() < MAX_ADDED_NUMBER && inputContext.isIncludeRefine()) {
                        boolean allAddedBrokenApiUsageFixed = true;
                        FixResult nextFixResult = null;
                        for (BrokenApiUsage addedBrokenApiUsage : addedBrokenApiUsageList) {
                            if (addedBrokenApiUsage.getBrokenApiType() == ApiTypeEnum.IMPORT) continue;
                            ArrayList<BrokenApiUsage> nextBrokenApiUsageList = new ArrayList<>(currentBrokenApiUsageList);
                            nextBrokenApiUsageList.addAll(addedBrokenApiUsageList);
                            nextFixResult = FixEngine.fix(clonedFixFileProcessor, llmFixModel, rootDir, projectDir, addedBrokenApiUsage, nextBrokenApiUsageList,
                                    inputContext, fixDepth + 1);
                            List<BrokenApiUsage> nextAddedBrokenApiUsageList = nextFixResult.getAddedBrokenApiUsageList();
                            if (CollUtil.isNotEmpty(nextAddedBrokenApiUsageList)) {
                                allAddedBrokenApiUsageFixed = false;
                                break;
                            }
                        }
                        if (allAddedBrokenApiUsageFixed) {
                            log.info("The all added broken api usage are fixed");
                            fixFileProcessor.setTempFixFileMap(clonedFixFileProcessor.getTempFixFileMap());
                            fixSuccessStatus = true;
                        }
                    }
                } else {
                    // if it is having no newly added broken API usage
                    fixFileProcessor.setTempFixFileMap(clonedFixFileProcessor.getTempFixFileMap());
                    // direct return the fix result generate before
                    return fixResult;
                }

                if (fixSuccessStatus) {
                    // fix file processor has added the fix code file
                    return checkFixResult(fixFileProcessor, rootDir, brokenApiUsage, brokenApiUsageList, null, codeFile, cacheDir);
                }
            } else {
                llmFixModel.clearLatestHistory();
            }
        }

        // If the max fix attempts are exceeded and the error isn't fixed, return failure
        return FixResult.builder().fixStatus(false).fixType(FixProcessEnum.NOT_FIXED)
                .brokenApiUsageList(brokenApiUsageList).addedBrokenApiUsageList(Collections.emptyList()).build();
    }

    private static boolean isValidErrorProblemLocation(ErrorProblemLocation errorProblemLocation) {
        return errorProblemLocation != null && !errorProblemLocation.isTransitiveDependencyRemoved();
    }

    // extract the client code contains the error line number
    private static void extractClientUsage(File fixProcessedFile, BrokenApiUsage brokenApiUsage,
                                           File clientJarFile, File codeFile, InputContext inputContext) {
        Integer currentErrorLineNumber = brokenApiUsage.getBrokenApi().getErrorLineNumber();
        Integer mappedLineNumber = CodeMappingUtil.mappingCodeWithLineNumber(fixProcessedFile, codeFile, currentErrorLineNumber);
        if (mappedLineNumber == -1) mappedLineNumber = currentErrorLineNumber;

        ApiSignature apiSignature = brokenApiUsage.getApiSignature();

        String clientSlicedCode = "";
        List<Integer> taintedLineNumbers;
        if (apiSignature != null) {
            // still slicing in the original file, due to the client jar file can't be updated
            CodeSlicer.initSlicingEnvironment(clientJarFile);

            CodeSlicer codeSlicer = SlicingFactory.getCodeSlicer(codeFile, List.of(mappedLineNumber), List.of(clientJarFile), apiSignature);
            if (codeSlicer != null) {
                SlicingResult clientSlicingResult = codeSlicer.slicedCodeWithSyntaxCompletion();
                taintedLineNumbers = clientSlicingResult.getTaintedLineNumbers();
                clientSlicedCode = clientSlicingResult.getSlicedCode();
            } else {
                clientSlicedCode = JDTUtil.getStatementByLineNumber(codeFile, mappedLineNumber);
                taintedLineNumbers = List.of(mappedLineNumber);
            }
        } else {
            clientSlicedCode = JDTUtil.getStatementByLineNumber(codeFile, mappedLineNumber);
            taintedLineNumbers = List.of(mappedLineNumber);
        }

        brokenApiUsage.setSlicedBrokenCode(clientSlicedCode);

        if (inputContext.isIncludeSlicing()) {
            try {
                // Note: The error line number needs to be mapped to the fixed processed file,
                // not directly to the original code file
                List<Integer> mappedTaintedLineNumbers = new ArrayList<>();
                for (Integer taintedLineNumber : taintedLineNumbers) {
                    Integer lineNumber = CodeMappingUtil.mappingCodeWithLineNumber(codeFile, fixProcessedFile, taintedLineNumber);
                    if (lineNumber != -1) mappedTaintedLineNumbers.add(lineNumber);
                }
                if (CollUtil.isEmpty(mappedTaintedLineNumbers)) {
                    mappedTaintedLineNumbers.add(currentErrorLineNumber);
                }

                String brokenContent = BrokenApiContentExtractor.extractBrokenContent(fixProcessedFile, mappedTaintedLineNumbers);
                brokenApiUsage.setBrokenContent(brokenContent);
            } catch (BadLocationException e) {
                log.info("ClientBrokenAPIUsageExtractionError: ", e);
            }
        } else {
            String entireCode = new FileReader(fixProcessedFile).readString();
            brokenApiUsage.setBrokenContent(entireCode);
        }
    }

    /**
     * merge the previous code file and llm code file
     *
     * @param previousFile   The original code file to be repaired
     * @param promptCodeFile The code file providing prompts to the large language model for repair
     * @param llmCodeFile    The code file generated by the large language model after repair
     * @param cacheDir       The directory used for storing cache files
     * @param tempFilePrefix The prefix for cache file names
     * @return The fix code file
     */
    private static File mergeToFile(BrokenApiUsage brokenApiUsage, File previousFile, File promptCodeFile, File llmCodeFile,
                                    File cacheDir, String tempFilePrefix) {
        log.info("Start Merge the Original Code With LLM Code...");
        CompilationUnit previousCompilationUnit = JDTUtil.parseCode(previousFile);
        CodeElementMapper codeElementMapper = new CodeElementMapper(promptCodeFile, llmCodeFile);
        PatchChecker patchChecker = new PatchChecker(brokenApiUsage, codeElementMapper);
        patchChecker.check();

        CodeMergeVisitor codeMergeVisitor = new CodeMergeVisitor(previousFile, previousCompilationUnit, codeElementMapper);
        previousCompilationUnit.accept(codeMergeVisitor);
        // rewrite the source code
        Document doc = new Document(new FileReader(previousFile).readString());
        TextEdit edits = codeMergeVisitor.getMergeRewrite().rewriteAST(doc, null);
        try {
            edits.apply(doc);
            String fixCode = new CodeFormatter(doc.get()).startFormat();
            return saveFixProcessFile(cacheDir, tempFilePrefix, fixCode);
        } catch (Exception ignored) {
        }
        return null;
    }

    // return the fixed code file
    private static LLMFixResult callLLM(LLMFixModel llmFixModel, FixPromptGenerator fixPromptGenerator,
                                        BrokenApiUsage brokenApiUsage, File cacheDir) {
        log.info("Start Request the LLM...");
        String prompt;
        String answer;
        prompt = fixPromptGenerator.generate();
        try {
            answer = llmFixModel.call(prompt);
        } catch (Exception e) {
            answer = null;
        }
        if (StrUtil.isEmpty(answer)) answer = brokenApiUsage.getBrokenContent();

        String prefixFileName = FileNameUtil.getPrefix(brokenApiUsage.getBrokenApi().getFilePath());
        PROMPT_LLM_CODE_FILE_COUNT += 1;

        // save the prompt and LLM response
        File promptFile = savePromptFile(cacheDir, prefixFileName, PROMPT_LLM_CODE_FILE_COUNT, prompt);
        File llmCodeFile = saveLLMCodeFile(cacheDir, prefixFileName, PROMPT_LLM_CODE_FILE_COUNT, answer);

        return new LLMFixResult(promptFile, llmCodeFile, prompt, answer);
    }

    private static final Map<ApiSignature, JavaDocHint> JAVA_DOC_HINT_CACHE = new ConcurrentHashMap<>();

    private static JavaDocHint retrieveJavaDocHint(BrokenApiUsage brokenApiUsage, File libraryDatabaseDir) {
        log.info("Start Retrieve JavaDoc Hint...");
        ApiSignature apiSignature = brokenApiUsage.getApiSignature();
        if (JAVA_DOC_HINT_CACHE.containsKey(apiSignature)) return JAVA_DOC_HINT_CACHE.get(apiSignature);

        JavadocFixHintProcessor javadocFixHintProcessor = new JavadocFixHintProcessor(brokenApiUsage, libraryDatabaseDir);
        JavaDocHint javaDocHint = javadocFixHintProcessor.extractHint();
        if (javaDocHint == null) return JavaDocHint.emptyInstance();

        JAVA_DOC_HINT_CACHE.put(apiSignature, javaDocHint);
        return javaDocHint;
    }

    private static final Map<ApiSignature, MigrationCaseHint> MIGRATION_CASE_HINT_CACHE = new ConcurrentHashMap<>();

    private static MigrationCaseHint retrieveApiUsageChangeHit(BrokenApiUsage brokenApiUsage, File libraryDatabaseDir, File cacheDir, InputContext inputContext) {
        log.info("Start Retrieve API Usage Change...");
        ApiSignature apiSignature = brokenApiUsage.getApiSignature();
        if (MIGRATION_CASE_HINT_CACHE.containsKey(apiSignature)) return MIGRATION_CASE_HINT_CACHE.get(apiSignature);

        SourceCodeFixHintProcessor sourceCodeFixHintProcessor = new SourceCodeFixHintProcessor(brokenApiUsage, libraryDatabaseDir,
                cacheDir, TOTAL_FIX_ROUND);
        // start extract the broken API usage context change
        MigrationCaseHint usageChangeHint = sourceCodeFixHintProcessor.extractHint(inputContext.isIncludeSlicing());
        if (usageChangeHint == null) return MigrationCaseHint.emptyInstance();

        MIGRATION_CASE_HINT_CACHE.put(apiSignature, usageChangeHint);
        return usageChangeHint;
    }

    private static File saveOriginalErrorJavaFile(File cacheDir, File codeFile) {
        File rootDir = FileUtil.file(cacheDir, "original_code_files");
        File copiedFile = new File(rootDir, codeFile.getName() + ".cache");
        FileUtil.copy(codeFile, copiedFile, true);
        return copiedFile;
    }

    private static File saveCodeInPromptFile(File cacheDir, File codeFile, String codeInPrompt) {
        CODE_IN_PROMPT_FILE_COUNT += 1;
        File rootDir = FileUtil.file(cacheDir, "code_in_prompt_files");
        File promptCodeFile = FileUtil.file(rootDir, StrUtil.format(CODE_IN_PROMPT_FILE_NAME, FileNameUtil.getPrefix(codeFile), CODE_IN_PROMPT_FILE_COUNT));
        return new FileWriter(promptCodeFile).write(codeInPrompt);
    }

    private static File savePromptFile(File cacheDir, String prefixFileName, Integer fileId, String prompt) {
        File rootDir = FileUtil.file(cacheDir, "prompt_files");
        File promptFile = FileUtil.file(rootDir, StrUtil.format(PROMPT_FILE_NAME, prefixFileName, fileId));
        return new FileWriter(promptFile).write(prompt);
    }

    private static File saveLLMCodeFile(File cacheDir, String prefixFileName, Integer fileId, String llmCode) {
        File rootDir = FileUtil.file(cacheDir, "llm_response_files");
        prefixFileName = prefixFileName.replaceAll("(?:llm|code|_|\\.java\\.cache|\\d)+", "");
        File llmCodeFile = FileUtil.file(rootDir, StrUtil.format(LLM_CODE_FILE_NAME, prefixFileName, fileId));
        return new FileWriter(llmCodeFile).write(new CodeFormatter(llmCode).startFormat());
    }

    private static File saveFixProcessFile(File cacheDir, String tempFilePrefix, String fixCode) {
        FIX_CODE_FILE_COUNT += 1;
        File rootDir = FileUtil.file(cacheDir, "fix_process_files");
        tempFilePrefix = tempFilePrefix.replaceAll("(?:fix|code|_|\\.java\\.cache|\\d)+", "");
        File fixCodeFile = FileUtil.file(rootDir, StrUtil.format(FIX_CODE_FILE_NAME, tempFilePrefix, FIX_CODE_FILE_COUNT));
        return new FileWriter(fixCodeFile).write(fixCode);
    }
}

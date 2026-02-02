package com.librarian.hint.extraction.sourcecode;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileWriter;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.json.JSONUtil;
import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.brokenapi.analyzer.locator.ErrorProblemLocation;
import com.librarian.common.format.CodeFormatter;
import com.librarian.hint.extraction.MigrationCaseHint;
import com.librarian.hint.extraction.konwledge.LibraryDatabaseManager;
import com.librarian.hint.extraction.similiarity.CodeSimilarityResult;
import com.librarian.hint.extraction.similiarity.SimilarityService;
import com.librarian.hint.extraction.slicing.CodeSlicer;
import com.librarian.hint.extraction.slicing.SlicingFactory;
import com.librarian.hint.extraction.slicing.SlicingResult;
import com.librarian.hint.extraction.sourcecode.localization.ApiLocationFactory;
import com.librarian.hint.extraction.sourcecode.localization.ApiLocator;
import com.librarian.hint.extraction.sourcecode.localization.entity.ApiLocation;
import com.librarian.hint.extraction.sourcecode.mapping.MappingSourceEnum;
import com.librarian.hint.extraction.sourcecode.mapping.RefactoringAnalyzer;
import com.librarian.hint.extraction.sourcecode.mapping.RefactoringAnalyzerFactory;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;

@Slf4j
public class SourceCodeFixHintProcessor {

    private static final Integer MAX_SLICING_THREAD_NUMBER = 20;

    private static final Integer MAX_SLICED_CODE_NUMBER = 15; // control the number of the sliced code, CPU workstation too slow

    private final BrokenApiUsage brokenApiUsage;

    private final File cacheDir;

    private final Integer fixRound;

    private final LibraryDatabaseManager libraryDatabaseManager;

    public SourceCodeFixHintProcessor(BrokenApiUsage brokenApiUsage, File libraryDatabaseDir,
                                      File cacheDir, Integer fixRound) {
        this.brokenApiUsage = brokenApiUsage;
        this.cacheDir = cacheDir;
        this.fixRound = fixRound;
        this.libraryDatabaseManager = new LibraryDatabaseManager(libraryDatabaseDir);
    }

    private List<ApiLocation> locateShadowApiInOldLibraryVersion(ApiSignature apiSignature, MappingSourceEnum mappingSourceEnum) {
        // locate the api used in old library
        ErrorProblemLocation errorProblemLocation = brokenApiUsage.getBrokenApi().getErrorProblemLocation();
        String groupId = errorProblemLocation.getGroupId();
        String artifactId = errorProblemLocation.getArtifactId();
        String oldVersion = errorProblemLocation.getOldVersion();

        // resolve old version of library
        File oldLibrarySourceDir = switch (mappingSourceEnum) {
            case SOURCE_CODE -> libraryDatabaseManager.getLibrarySourceDir(groupId, artifactId, oldVersion);
            case TESTCASE_CODE -> libraryDatabaseManager.getLibraryTestcaseDir(groupId, artifactId, oldVersion);
        };

        if (FileUtil.exist(oldLibrarySourceDir)) {
            ApiLocator originalApiLocator = ApiLocationFactory.getApiLocator(oldLibrarySourceDir, apiSignature.getBrokenApiType(),
                    apiSignature);
            if (originalApiLocator == null) {
                log.warn(String.format(
                        "Could not locate original API of type '%s' with signature '%s' in %s",
                        brokenApiUsage.getBrokenApiType(),
                        brokenApiUsage.getApiSignature(),
                        oldLibrarySourceDir.getAbsolutePath()
                ));
                return new ArrayList<>();
            }
            if (mappingSourceEnum == MappingSourceEnum.SOURCE_CODE) {
                return originalApiLocator.retrieveApiLocation();
            } else {
                // The parsing environment requires the library source code to be passed in
                File librarySourceDir = libraryDatabaseManager.getLibrarySourceDir(groupId, artifactId, oldVersion);
                return originalApiLocator.retrieveApiLocation(List.of(librarySourceDir.getAbsolutePath()));
            }
        } else {
            return new ArrayList<>();
        }
    }

    private List<SourceCodeExtractionResult> extractHintFromOldLibraryVersion(List<ApiLocation> originalApiLocations) {
        List<SourceCodeExtractionResult> oldLibrarySlicedCodeList = new CopyOnWriteArrayList<>();
        ExecutorService executor = ThreadUtil.newExecutor(Integer.min(MAX_SLICING_THREAD_NUMBER, originalApiLocations.size()));
        CountDownLatch latch = new CountDownLatch(originalApiLocations.size());
        ErrorProblemLocation errorProblemLocation = brokenApiUsage.getBrokenApi().getErrorProblemLocation();
        String groupId = errorProblemLocation.getGroupId();
        String artifactId = errorProblemLocation.getArtifactId();
        String oldVersion = errorProblemLocation.getOldVersion();

        File oldLibraryJarFile = libraryDatabaseManager.getLibraryJarFile(groupId, artifactId, oldVersion);
        File oldLibraryTestcaseJarFile = libraryDatabaseManager.getLibraryTestcaseJarFile(groupId, artifactId, oldVersion);

        // init the slicing environment
        List<File> jarFileList = new ArrayList<>();
        if (FileUtil.exist(oldLibraryJarFile)) jarFileList.add(oldLibraryJarFile);
        if (FileUtil.exist(oldLibraryTestcaseJarFile)) jarFileList.add(oldLibraryTestcaseJarFile);

        CodeSlicer.initSlicingEnvironment(jarFileList);

        // multi-thread run slicing
        for (ApiLocation originalApiLocation : originalApiLocations) {
            executor.submit(() -> {
                try {
                    CodeSlicer libraryCodeSlicer = SlicingFactory.getCodeSlicer(
                            originalApiLocation.getLocatedFile(),
                            List.of(originalApiLocation.getStartLineNumber()),
                            jarFileList,
                            originalApiLocation.getTargetApiSignature());
                    if (libraryCodeSlicer != null) {
                        SlicingResult slicingResult = libraryCodeSlicer.slicedCodeWithSyntaxCompletion();
                        SourceCodeExtractionResult slicingResultPair = new SourceCodeExtractionResult(originalApiLocation, slicingResult);
                        oldLibrarySlicedCodeList.add(slicingResultPair);
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        try {
            latch.await();
        } catch (InterruptedException e) {
            log.error("MultiThreadRunSlicingError: ", e);
        } finally {
            executor.shutdown();
            log.info("OldVersionCodeSlicingFinish");
        }

        Collections.sort(oldLibrarySlicedCodeList);
        int end = Math.min(MAX_SLICED_CODE_NUMBER, oldLibrarySlicedCodeList.size());
        return oldLibrarySlicedCodeList.subList(0, end);
    }

    private List<ApiLocation> locateShadowApiInNewLibraryVersion(ApiSignature mappedApiSignature, MappingSourceEnum mappingSource) {
        // locate the mapped shadow API in new library version
        ErrorProblemLocation errorProblemLocation = brokenApiUsage.getBrokenApi().getErrorProblemLocation();
        String groupId = errorProblemLocation.getGroupId();
        String artifactId = errorProblemLocation.getArtifactId();
        String newVersion = errorProblemLocation.getNewVersion();

        File newLibrarySourceDir = switch (mappingSource) {
            case SOURCE_CODE -> libraryDatabaseManager.getLibrarySourceDir(groupId, artifactId, newVersion);
            case TESTCASE_CODE -> libraryDatabaseManager.getLibraryTestcaseDir(groupId, artifactId, newVersion);
        };

        if (FileUtil.exist(newLibrarySourceDir)) {
            ApiLocator newApiLocator = ApiLocationFactory.getApiLocator(newLibrarySourceDir, mappedApiSignature.getBrokenApiType(), mappedApiSignature);
            if (newApiLocator == null) {
                log.warn(String.format(
                        "Could not locate mapped API of type '%s' with signature '%s' in %s for version %s",
                        brokenApiUsage.getBrokenApiType(),
                        mappedApiSignature,
                        newLibrarySourceDir.getAbsolutePath(),
                        newVersion
                ));
                return new ArrayList<>();
            }
            if (mappingSource == MappingSourceEnum.SOURCE_CODE) {
                return newApiLocator.retrieveApiLocation();
            } else {
                // The parsing environment requires the library source code to be passed in.
                File librarySourceDir = libraryDatabaseManager.getLibrarySourceDir(groupId, artifactId, newVersion);
                return newApiLocator.retrieveApiLocation(List.of(librarySourceDir.getAbsolutePath()));
            }
        } else {
            return new ArrayList<>();
        }
    }

    private RetrieveCodeResult retrieveCodeChangeMapping(BrokenApiUsage brokenApiUsage, String clientSlicedCode,
                                                         List<SourceCodeExtractionResult> originalSlicingResultList,
                                                         MappingSourceEnum mappingSource, boolean enableSlicing) {
        ErrorProblemLocation errorProblemLocation = brokenApiUsage.getBrokenApi().getErrorProblemLocation();
        String groupId = errorProblemLocation.getGroupId();
        String artifactId = errorProblemLocation.getArtifactId();
        String oldVersion = errorProblemLocation.getOldVersion();
        String newVersion = errorProblemLocation.getNewVersion();

        List<CodeChangeMapping> codeChangeMappingList = new ArrayList<>();
        List<CodeSimilarityResult> oldLibraryCodeSimilarityList = new ArrayList<>();

        RefactoringAnalyzer refactoringAnalyzer = RefactoringAnalyzerFactory.getRefactoringAnalyzer(libraryDatabaseManager, groupId,
                artifactId, oldVersion, newVersion, mappingSource);

        for (SourceCodeExtractionResult extractionResult : originalSlicingResultList) {
            ApiLocation apiLocation = extractionResult.getApiLocation();
            ApiSignature locatedApiSignature = apiLocation.getLocatedApiSignature();
            if (locatedApiSignature == null) {
                log.warn("In code change mapping process, the 'locatedApiSignature' is null.");
                continue;
            }

            SlicingResult slicingResult = extractionResult.getSlicingResult();
            String oldLibrarySlicedCode = slicingResult.getSlicedCode();
            CodeSimilarityResult codeSimilarityResult = SimilarityService.calculateSimilarity(clientSlicedCode, oldLibrarySlicedCode);
            oldLibraryCodeSimilarityList.add(codeSimilarityResult);

            // map the shadow API (i.e., the API that invokes the broken API) to the upgraded version
            ApiSignature mappedLocatedApiSignature = refactoringAnalyzer.apiMapping(locatedApiSignature);

            List<ApiLocation> apiLocationList = locateShadowApiInNewLibraryVersion(mappedLocatedApiSignature, mappingSource);
            if (CollUtil.isNotEmpty(apiLocationList)) {
                if (apiLocationList.size() != 1) {
                    log.info("While mapping the shadow API to the upgraded version, multiple mapped APIs were identified.");
                }

                // get the API location of the mapped shadow API in the new library version
                ApiLocation newApiLocation = apiLocationList.get(0);
                Integer criterionLineNumber = slicingResult.getCriterionLineNumber();

                // extract the code change mapping
                File newVersionJarFile = libraryDatabaseManager.getLibraryJarFile(groupId, artifactId, newVersion);
                File newVersionTestcaseJarFile = libraryDatabaseManager.getLibraryTestcaseJarFile(groupId, artifactId, newVersion);
                List<File> jarFileList = new ArrayList<>();
                if (FileUtil.exist(newVersionJarFile)) jarFileList.add(newVersionJarFile);
                if (FileUtil.exist(newVersionTestcaseJarFile)) jarFileList.add(newVersionTestcaseJarFile);

                CodeChangeMapping codeChangeMapping = CodeChangeMappingExtractor.extract(extractionResult, codeSimilarityResult,
                        criterionLineNumber, newApiLocation, jarFileList, enableSlicing);
                if (codeChangeMapping != null) {
                    codeChangeMappingList.add(codeChangeMapping);
                } else {
                    log.warn("The extracted code mapping is null");
                }
            }
        }

        RetrieveCodeResult retrieveCodeResult = new RetrieveCodeResult();
        retrieveCodeResult.setCodeChangeMappingList(codeChangeMappingList);
        retrieveCodeResult.setOldLibraryCodeSimilarityList(oldLibraryCodeSimilarityList);
        return retrieveCodeResult;
    }

    public MigrationCaseHint extractHint(boolean enableSlicing) {
        ErrorProblemLocation errorProblemLocation = brokenApiUsage.getBrokenApi().getErrorProblemLocation();
        if (errorProblemLocation == null) {
            return null;
        }

        String groupId = errorProblemLocation.getGroupId();
        String artifactId = errorProblemLocation.getArtifactId();
        String oldVersion = errorProblemLocation.getOldVersion();
        String newVersion = errorProblemLocation.getNewVersion();
        String clientSlicedCode = brokenApiUsage.getSlicedBrokenCode();

        MigrationCaseHint migrationCaseHint = new MigrationCaseHint();

        // map the broken API to the upgraded version
        RefactoringAnalyzer refactoringAnalyzer = RefactoringAnalyzerFactory.getRefactoringAnalyzer(libraryDatabaseManager, groupId,
                artifactId, oldVersion, newVersion, MappingSourceEnum.SOURCE_CODE);
        ApiSignature mappedApiSignature = refactoringAnalyzer.apiMapping(brokenApiUsage.getApiSignature());
        migrationCaseHint.setMappedApiSignature(mappedApiSignature);

        //  the source name of the fix hint (i.e. test source code and source code) ---> code mapping list
        Map<String, List<CodeChangeMapping>> codeMappingListMap = new HashMap<>();

        for (MappingSourceEnum mappingSource : MappingSourceEnum.values()) {
            // locate the shadow API in the old library version
            List<ApiLocation> apiLocations = this.locateShadowApiInOldLibraryVersion(brokenApiUsage.getApiSignature(), mappingSource);
            // use slicing on the shadow API to extract fix hints from the source code of the old version of the library
            List<SourceCodeExtractionResult> extractionResultList = this.extractHintFromOldLibraryVersion(apiLocations);

            // retrieve code mapping example
            RetrieveCodeResult retrieveCodeResult = this.retrieveCodeChangeMapping(brokenApiUsage, clientSlicedCode,
                    extractionResultList, mappingSource, enableSlicing);

            List<CodeChangeMapping> sourceCodeChangeMappingList = retrieveCodeResult.getCodeChangeMappingList();
            if (CollUtil.isNotEmpty(sourceCodeChangeMappingList)) {
                codeMappingListMap.put(mappingSource.name(), sourceCodeChangeMappingList);
            }
        }

        List<CodeChangeMapping> codeChangeMappingList = null;
        if (codeMappingListMap.containsKey(MappingSourceEnum.TESTCASE_CODE.name())) {
            // first consider the fix hint from the test source code
            codeChangeMappingList = codeMappingListMap.get(MappingSourceEnum.TESTCASE_CODE.name());
        } else if (codeMappingListMap.containsKey(MappingSourceEnum.SOURCE_CODE.name())) {
            // then consider the fix hint from the source code
            codeChangeMappingList = codeMappingListMap.get(MappingSourceEnum.SOURCE_CODE.name());
        }

        if (codeChangeMappingList == null) codeChangeMappingList = new ArrayList<>();

        codeChangeMappingList.sort(new CodeChangeMappingComparator());

        // save the migration cases to cache directory
        saveMigrationCases(clientSlicedCode, codeChangeMappingList, cacheDir);
        migrationCaseHint.setCodeChangeMappingList(codeChangeMappingList);
        migrationCaseHint.setClientSlicedCode(clientSlicedCode);

        return migrationCaseHint;
    }

    private void saveMigrationCases(String clientSlicedCode, List<CodeChangeMapping> codeChangeMappingList, File cacheDir) {
        File slicedClientCodeFile = FileUtil.file(cacheDir, "client_code_" + fixRound + ".java.cache");
        File codeMappingFile = FileUtil.file(cacheDir, "code_mapping_" + fixRound + ".json");
        new FileWriter(slicedClientCodeFile).write(new CodeFormatter(clientSlicedCode).startFormat());
        new FileWriter(codeMappingFile).write(JSONUtil.toJsonPrettyStr(codeChangeMappingList));
    }
}

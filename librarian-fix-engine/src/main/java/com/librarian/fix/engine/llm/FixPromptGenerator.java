package com.librarian.fix.engine.llm;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.resource.ClassPathResource;
import cn.hutool.core.util.StrUtil;
import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.brokenapi.analyzer.locator.ErrorProblemLocation;
import com.librarian.common.util.IOUtil;
import com.librarian.hint.extraction.FixHint;
import com.librarian.hint.extraction.JavaDocHint;
import com.librarian.hint.extraction.MigrationCaseHint;
import com.librarian.hint.extraction.sourcecode.CodeChangeMapping;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jdt.internal.compiler.problem.DefaultProblem;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

@Slf4j
public class FixPromptGenerator {
    private final static String PROMPT_TEMPLATE_FILE_NAME = "fix_code_template.txt";

    private final static String PROMPT_TEMPLATE;

    static {
        try {
            PROMPT_TEMPLATE = IOUtil.readString(new ClassPathResource(PROMPT_TEMPLATE_FILE_NAME).getStream());
        } catch (IOException e) {
            log.error("ReadPromptTemplateError: ", e);
            throw new RuntimeException(e);
        }
    }

    private final BrokenApiUsage brokenApiUsage;

    private final FixHint fixHint;

    private final boolean enableSignatureChange;

    private Integer retryCount;

    public FixPromptGenerator(BrokenApiUsage brokenApiUsage, FixHint fixHint, boolean enableSignatureChange) {
        this.brokenApiUsage = brokenApiUsage;
        this.fixHint = fixHint;
        this.enableSignatureChange = enableSignatureChange;
        this.retryCount = -1;
    }

    public String generate() {
        this.retryCount += 1;
        BrokenApi brokenApi = brokenApiUsage.getBrokenApi();
        String groupId = "None";
        String artifactId = "None";
        String oldVersion = "None";
        String newVersion = "None";
        ErrorProblemLocation errorProblemLocation = brokenApi.getErrorProblemLocation();
        if (errorProblemLocation != null) {
            groupId = errorProblemLocation.getGroupId();
            artifactId = errorProblemLocation.getArtifactId();
            oldVersion = errorProblemLocation.getOldVersion();
            newVersion = errorProblemLocation.getNewVersion();
        }

        ApiSignature apiSignature = brokenApiUsage.getApiSignature();
        String apiSignatureStr;
        if (apiSignature != null && enableSignatureChange) {
            apiSignatureStr = apiSignature.toString();
        } else {
            apiSignatureStr = "None";
        }

        JavaDocHint javaDocHint = fixHint.getJavaDocHint();
        String javaDocContent = "None";
        if (javaDocHint != null) {
            javaDocContent = javaDocHint.getJavaDocContent() != null ? javaDocHint.getJavaDocContent() : "None";
        }

        MigrationCaseHint migrationCaseHint = fixHint.getMigrationCaseHint();
        ShadowFixCase shadowFixCase = chooseShadowFixCase();
        String mappedApiSignature = "None";
        if (migrationCaseHint != null) {
            mappedApiSignature = getMappedApiSignature(brokenApiUsage.getApiSignature(), migrationCaseHint.getMappedApiSignature());
        }

        String oldLibrarySlicedCode = shadowFixCase.getPreviousCode();
        String newLibrarySlicedCode = shadowFixCase.getRefactoredCode();

        return String.format(PROMPT_TEMPLATE, groupId, artifactId, oldVersion, newVersion, apiSignatureStr, mappedApiSignature,
                brokenApiUsage.getBrokenContent(), brokenApiUsage.getBrokenStatement(), getCompilationErrorMessage(brokenApi),
                oldLibrarySlicedCode, newLibrarySlicedCode, javaDocContent);
    }

    private String getCompilationErrorMessage(BrokenApi brokenApi) {
        DefaultProblem problem = brokenApi.getProblem();
        String errorMessage = problem.getMessage();
        String errorArguments = String.join(",", problem.getArguments());
        return StrUtil.format("Compilation Error Message: {}, Arguments: {}", errorMessage, errorArguments);
    }

    private String getMappedApiSignature(ApiSignature apiSignature, ApiSignature mappedApiSignature) {
        if (mappedApiSignature == null || Objects.equals(apiSignature, mappedApiSignature)) {
            return "";
        } else {
            return "You should now use **" + mappedApiSignature + "** in the new version.";
        }
    }

    private ShadowFixCase chooseShadowFixCase() {
        String previousCode = "None";
        String refactoredCode = "None";

        MigrationCaseHint migrationCaseHint = fixHint.getMigrationCaseHint();
        if (migrationCaseHint != null) {
            List<CodeChangeMapping> codeChangeMappingList = migrationCaseHint.getCodeChangeMappingList();

            if (CollUtil.isNotEmpty(codeChangeMappingList)) {
                // if code mapping list is not null, first use the code mapping to fix
                if (retryCount < migrationCaseHint.getCodeChangeMappingList().size()) {
                    CodeChangeMapping codeChangeMapping = codeChangeMappingList.get(retryCount);
                    return new ShadowFixCase(codeChangeMapping.getPreviousCode(), codeChangeMapping.getRefactoredCode());
                } else {
                    CodeChangeMapping codeChangeMapping = codeChangeMappingList.get(0);
                    return new ShadowFixCase(codeChangeMapping.getPreviousCode(), codeChangeMapping.getRefactoredCode());
                }
            }
        }
        return new ShadowFixCase(previousCode, refactoredCode);
    }
}

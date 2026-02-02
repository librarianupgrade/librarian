package com.librarian.brokenapi.analyzer;

import cn.hutool.core.annotation.PropIgnore;
import cn.hutool.core.io.FileUtil;
import com.librarian.ast.analyzer.domain.DeprecationResult;
import com.librarian.ast.analyzer.domain.ErrorResult;
import com.librarian.brokenapi.analyzer.locator.DeprecationProblemLocation;
import com.librarian.brokenapi.analyzer.locator.ErrorProblemLocation;
import com.librarian.maven.dependency.DependencyTreeResolver;
import lombok.Getter;
import lombok.Setter;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.internal.compiler.problem.DefaultProblem;

import java.io.File;
import java.util.List;
import java.util.Objects;

@Getter
@Setter
public class BrokenApi {
    private String moduleName;

    private String errorMessage;

    private String filePath;

    private Integer errorId;

    private String errorType;

    private Integer errorLineNumber;

    private String originatingFileName;

    private List<String> arguments;

    @PropIgnore
    private File codeFile;

    @PropIgnore
    private CompilationUnit oldAST;

    @PropIgnore
    private CompilationUnit newAST;

    @PropIgnore
    private DependencyTreeResolver oldTreeResolver;

    @PropIgnore
    private DependencyTreeResolver newTreeResolver;

    @PropIgnore
    private DefaultProblem problem;

    @PropIgnore
    private ErrorProblemLocation errorProblemLocation;

    @PropIgnore
    private DeprecationProblemLocation deprecationProblemLocation;

    @PropIgnore
    private ModuleLocation moduleLocation;

    @PropIgnore
    private ApiSignature apiSignature;

    @Override
    public String toString() {
        return "ErrorResult{" + "errorType='" + errorType + '\'' +
                ", filePath='" + filePath + '\'' +
                ", arguments=" + arguments +
                ", apiSignature=" + apiSignature +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        BrokenApi that = (BrokenApi) o;
        return Objects.equals(problem, that.problem);
    }

    @Override
    public int hashCode() {
        return problem.hashCode();
    }

    public boolean isUnderSourceDirectory() {
        File sourceDirectory = moduleLocation.getSourceDirectory();
        return FileUtil.isSub(sourceDirectory, codeFile);
    }

    public boolean isUnderTestcaseDirectory() {
        File testcaseDirectory = moduleLocation.getTestcaseDirectory();
        return FileUtil.isSub(testcaseDirectory, codeFile);
    }

    public static BrokenApi fromErrorResult(ErrorResult errorResult) {
        BrokenApi brokenApi = new BrokenApi();
        brokenApi.setModuleName(errorResult.getModuleName());
        brokenApi.setErrorMessage(errorResult.getErrorMessage());
        brokenApi.setFilePath(errorResult.getFilePath());
        brokenApi.setErrorId(errorResult.getErrorId());
        brokenApi.setErrorType(errorResult.getErrorType());
        brokenApi.setErrorLineNumber(errorResult.getErrorLineNumber());
        brokenApi.setOriginatingFileName(errorResult.getOriginatingFileName());
        brokenApi.setArguments(errorResult.getArguments());
        brokenApi.setCodeFile(errorResult.getCodeFile());
        brokenApi.setOldAST(errorResult.getOldAST());
        brokenApi.setNewAST(errorResult.getNewAST());
        brokenApi.setOldTreeResolver(errorResult.getOldTreeResolver());
        brokenApi.setNewTreeResolver(errorResult.getNewTreeResolver());
        brokenApi.setProblem(errorResult.getProblem());
        return brokenApi;
    }

    public static BrokenApi fromDeprecationResult(DeprecationResult deprecationResult) {
        BrokenApi brokenApi = new BrokenApi();
        brokenApi.setModuleName(deprecationResult.getModuleName());
        brokenApi.setErrorMessage(deprecationResult.getDeprecatedMessage());
        brokenApi.setFilePath(deprecationResult.getFilePath());
        brokenApi.setErrorId(deprecationResult.getDeprecatedId());
        brokenApi.setErrorType(deprecationResult.getDeprecatedType());
        brokenApi.setErrorLineNumber(deprecationResult.getDeprecatedLineNumber());
        brokenApi.setOriginatingFileName(deprecationResult.getOriginatingFileName());
        brokenApi.setArguments(deprecationResult.getArguments());
        brokenApi.setCodeFile(deprecationResult.getCodeFile());
        brokenApi.setOldAST(deprecationResult.getOldAST());
        brokenApi.setNewAST(deprecationResult.getNewAST());
        brokenApi.setOldTreeResolver(deprecationResult.getOldTreeResolver());
        brokenApi.setNewTreeResolver(deprecationResult.getNewTreeResolver());
        brokenApi.setProblem(deprecationResult.getProblem());
        return brokenApi;
    }
}

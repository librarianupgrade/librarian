package com.librarian.ast.analyzer.result;

import com.librarian.ast.analyzer.EnhancedMavenProjectCompilationAnalyzer;
import com.librarian.ast.analyzer.domain.ErrorResult;
import com.librarian.maven.dependency.module.MavenProjectModel;
import lombok.Getter;

import java.util.List;

@Getter
public class ExtractCompilationErrorResult {
    private final EnhancedMavenProjectCompilationAnalyzer compilationAnalyzer;

    private final List<ErrorResult> errorResultList;

    private final MavenProjectModel oldMavenProjectModel;

    private final MavenProjectModel newMavenProjectModel;

    public ExtractCompilationErrorResult(EnhancedMavenProjectCompilationAnalyzer compilationAnalyzer, List<ErrorResult> errorResultList,
                                         MavenProjectModel oldMavenProjectModel, MavenProjectModel newMavenProjectModel) {
        this.compilationAnalyzer = compilationAnalyzer;
        this.errorResultList = errorResultList;
        this.oldMavenProjectModel = oldMavenProjectModel;
        this.newMavenProjectModel = newMavenProjectModel;
    }
}

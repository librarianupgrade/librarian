package com.librarian.hint.extraction.sourcecode.localization;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.hint.extraction.sourcecode.localization.entity.ApiLocation;
import com.librarian.hint.extraction.sourcecode.localization.visitor.FieldApiUsageVisitor;
import org.eclipse.jdt.core.dom.CompilationUnit;

import java.io.File;
import java.util.List;

public class FieldApiUsageLocator extends ApiLocator {
    public FieldApiUsageLocator(File projectDir, ApiSignature apiSignature) {
        super(projectDir, apiSignature);
    }

    @Override
    protected List<ApiLocation> locateInFile(File sourceFile, CompilationUnit ast, ApiSignature apiSignature) {
        FieldApiUsageVisitor fieldApiUsageVisitor = new FieldApiUsageVisitor(ast, sourceFile, apiSignature);
        ast.accept(fieldApiUsageVisitor);
        return fieldApiUsageVisitor.getApiLocations();
    }
}

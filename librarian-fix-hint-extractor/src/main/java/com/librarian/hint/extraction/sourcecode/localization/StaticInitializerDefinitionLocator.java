package com.librarian.hint.extraction.sourcecode.localization;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.hint.extraction.sourcecode.localization.entity.ApiLocation;
import com.librarian.hint.extraction.sourcecode.localization.visitor.StaticInitializerDefinitionVisitor;
import org.eclipse.jdt.core.dom.CompilationUnit;

import java.io.File;
import java.util.List;

public class StaticInitializerDefinitionLocator extends ApiLocator {
    public StaticInitializerDefinitionLocator(File projectDir, ApiSignature apiSignature) {
        super(projectDir, apiSignature);
    }

    @Override
    protected List<ApiLocation> locateInFile(File sourceFile, CompilationUnit ast, ApiSignature apiSignature) {
        StaticInitializerDefinitionVisitor initializerDefinitionVisitor = new StaticInitializerDefinitionVisitor(ast, sourceFile, apiSignature);
        ast.accept(initializerDefinitionVisitor);
        return initializerDefinitionVisitor.getApiLocations();
    }
}

package com.librarian.hint.extraction.sourcecode.localization;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.hint.extraction.sourcecode.localization.entity.ApiLocation;
import com.librarian.hint.extraction.sourcecode.localization.visitor.MethodApiDefinitionVisitor;
import org.eclipse.jdt.core.dom.CompilationUnit;

import java.io.File;
import java.util.List;

public class MethodApiDefinitionLocator extends ApiLocator {

    public MethodApiDefinitionLocator(File projectDir, ApiSignature apiSignature) {
        super(projectDir, apiSignature);
    }

    @Override
    protected List<ApiLocation> locateInFile(File sourceFile, CompilationUnit ast, ApiSignature apiSignature) {
        MethodApiDefinitionVisitor methodApiDefinitionVisitor = new MethodApiDefinitionVisitor(ast, sourceFile, apiSignature);
        ast.accept(methodApiDefinitionVisitor);
        return methodApiDefinitionVisitor.getApiLocations();
    }
}

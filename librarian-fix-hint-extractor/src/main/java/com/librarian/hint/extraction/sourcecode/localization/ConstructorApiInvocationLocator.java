package com.librarian.hint.extraction.sourcecode.localization;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.hint.extraction.sourcecode.localization.entity.ApiLocation;
import com.librarian.hint.extraction.sourcecode.localization.visitor.ConstructorApiInvocationVisitor;
import org.eclipse.jdt.core.dom.CompilationUnit;

import java.io.File;
import java.util.List;

public class ConstructorApiInvocationLocator extends ApiLocator {
    public ConstructorApiInvocationLocator(File projectDir, ApiSignature apiSignature) {
        super(projectDir, apiSignature);
    }

    @Override
    protected List<ApiLocation> locateInFile(File sourceFile, CompilationUnit ast, ApiSignature apiSignature) {
        ConstructorApiInvocationVisitor constructorApiInvocationVisitor = new ConstructorApiInvocationVisitor(ast, sourceFile, apiSignature);
        ast.accept(constructorApiInvocationVisitor);
        return constructorApiInvocationVisitor.getApiLocations();
    }
}

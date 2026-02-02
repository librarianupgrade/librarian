package com.librarian.hint.extraction.sourcecode.localization;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.hint.extraction.sourcecode.localization.entity.ApiLocation;
import com.librarian.hint.extraction.sourcecode.localization.visitor.ClassApiDefinitionVisitor;
import org.eclipse.jdt.core.dom.CompilationUnit;

import java.io.File;
import java.util.List;

public class ClassApiDefinitionLocator extends ApiLocator {
    public ClassApiDefinitionLocator(File projectDir, ApiSignature apiSignature) {
        super(projectDir, apiSignature);
    }

    @Override
    protected List<ApiLocation> locateInFile(File sourceFile, CompilationUnit ast, ApiSignature apiSignature) {
        ClassApiDefinitionVisitor classApiDefinitionVisitor = new ClassApiDefinitionVisitor(ast, sourceFile, apiSignature);
        ast.accept(classApiDefinitionVisitor);
        return classApiDefinitionVisitor.getApiLocations();
    }
}

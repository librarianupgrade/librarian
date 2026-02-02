package com.librarian.hint.extraction.sourcecode.localization.entity;

import lombok.Getter;
import lombok.Setter;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.TypeDeclaration;

@Setter
@Getter
public class StaticInitializerDefinitionLocation extends ApiLocation {
    private TypeDeclaration typeDeclaration;

    private CompilationUnit compilationUnit;
}

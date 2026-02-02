package com.librarian.hint.extraction.sourcecode.localization.entity;

import lombok.Getter;
import lombok.Setter;
import org.eclipse.jdt.core.dom.AbstractTypeDeclaration;
import org.eclipse.jdt.core.dom.FieldDeclaration;
import org.eclipse.jdt.core.dom.MethodDeclaration;
import org.eclipse.jdt.core.dom.Statement;

@Getter
@Setter
public class ClassApiUsageLocation extends ApiLocation {

    private Statement statement;

    // if the class API is used in the type declaration (i.e., extended super class name and implemented interface name)
    private AbstractTypeDeclaration typeDeclaration;

    // if the class API is used in the method declaration (i.e., the class type used in the method statement)
    private MethodDeclaration methodDeclaration;

    // if the class API is ued in the field declaration (i.e., field type)
    private FieldDeclaration fieldDeclaration;
}

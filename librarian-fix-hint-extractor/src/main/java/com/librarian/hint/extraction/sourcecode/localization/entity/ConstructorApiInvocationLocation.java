package com.librarian.hint.extraction.sourcecode.localization.entity;

import lombok.Getter;
import lombok.Setter;
import org.eclipse.jdt.core.dom.ClassInstanceCreation;
import org.eclipse.jdt.core.dom.SuperConstructorInvocation;

@Getter
@Setter
public class ConstructorApiInvocationLocation extends ApiLocation {
    private ClassInstanceCreation instanceCreationStatement;

    private SuperConstructorInvocation superConstructorInvocation;
}

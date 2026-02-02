package com.librarian.hint.extraction.slicing.snippet;

import lombok.Getter;
import lombok.Setter;
import org.eclipse.jdt.core.dom.AbstractTypeDeclaration;
import org.eclipse.jdt.core.dom.MethodDeclaration;

import java.util.List;

@Getter
@Setter
public class InsideMethodDeclaration {

    private List<Integer> targetLineNumberList;

    private MethodDeclaration methodDeclaration;

    private AbstractTypeDeclaration parentTypeDeclaration;
}

package com.librarian.hint.extraction.slicing.snippet;

import lombok.Getter;
import lombok.Setter;
import org.eclipse.jdt.core.dom.AbstractTypeDeclaration;
import org.eclipse.jdt.core.dom.BodyDeclaration;

import java.util.List;

@Getter
@Setter
public class OutsideBodyDeclaration {
    private List<Integer> targetLineNumberList;

    private BodyDeclaration bodyDeclaration;

    private AbstractTypeDeclaration parentTypeDeclaration;
}

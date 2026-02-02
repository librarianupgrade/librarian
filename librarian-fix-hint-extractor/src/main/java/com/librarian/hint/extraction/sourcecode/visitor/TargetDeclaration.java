package com.librarian.hint.extraction.sourcecode.visitor;

import lombok.Getter;
import lombok.Setter;
import org.eclipse.jdt.core.dom.BodyDeclaration;
import org.eclipse.jdt.core.dom.CompilationUnit;

import java.io.File;

@Getter
@Setter
public class TargetDeclaration {
    private final BodyDeclaration bodyDeclaration;

    private final CompilationUnit compilationUnit;

    private final File targetFile;

    public TargetDeclaration(BodyDeclaration bodyDeclaration, CompilationUnit compilationUnit, File targetFile) {
        this.bodyDeclaration = bodyDeclaration;
        this.compilationUnit = compilationUnit;
        this.targetFile = targetFile;
    }

    public Integer getStartLineNumber() {
        int startPosition = bodyDeclaration.getStartPosition();
        return compilationUnit.getLineNumber(startPosition);
    }

    public Integer getEndLineNumber() {
        int endPosition = bodyDeclaration.getStartPosition() + bodyDeclaration.getLength() - 1;
        return compilationUnit.getLineNumber(endPosition);
    }
}

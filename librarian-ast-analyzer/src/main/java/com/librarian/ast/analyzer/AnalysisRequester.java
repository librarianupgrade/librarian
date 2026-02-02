package com.librarian.ast.analyzer;

import lombok.Getter;
import org.eclipse.jdt.core.dom.CompilationUnit;

import java.io.File;

@Getter
public abstract class AnalysisRequester {
    public synchronized void accept(File codeFile, CompilationUnit ast) {
    }
}

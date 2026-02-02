package com.librarian.fix.engine.llm;

import lombok.Getter;
import lombok.Setter;

import java.io.File;

@Getter
@Setter
public class LLMFixResult {

    private File promptFile;

    private File llmCodeFile;

    private String llmPrompt;

    private String llmCode;

    public LLMFixResult() {

    }

    public LLMFixResult(File promptFile, File llmCodeFile, String llmPrompt, String llmCode) {
        this.promptFile = promptFile;
        this.llmCodeFile = llmCodeFile;
        this.llmPrompt = llmPrompt;
        this.llmCode = llmCode;
    }
}

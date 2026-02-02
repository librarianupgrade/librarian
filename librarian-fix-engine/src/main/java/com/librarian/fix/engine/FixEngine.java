package com.librarian.fix.engine;

import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.common.input.InputContext;
import com.librarian.fix.engine.fixer.CodeFixer;
import com.librarian.fix.engine.fixer.CodeFixerFactory;
import com.librarian.fix.engine.llm.LLMFixModel;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.List;

@Slf4j
public class FixEngine {
    public static FixResult fix(FixFileProcessor fixFileProcessor, LLMFixModel llmFixModel, File rootDir, File projectDir,
                                BrokenApiUsage brokenApiUsage, List<BrokenApiUsage> brokenApiUsageList,
                                InputContext inputContext, int fixDepth) {

        CodeFixer codeFixer = CodeFixerFactory.getCodeFixer(brokenApiUsage);
        return codeFixer.fix(fixFileProcessor, llmFixModel, rootDir, projectDir, brokenApiUsage,
                brokenApiUsageList, inputContext, fixDepth);
    }
}

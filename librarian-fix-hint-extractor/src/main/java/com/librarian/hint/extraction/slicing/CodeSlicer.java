package com.librarian.hint.extraction.slicing;

import cn.hutool.core.collection.CollUtil;
import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.common.util.SootUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.List;

@Slf4j
public abstract class CodeSlicer {
    protected final File slicedFile; // target slicing file
    protected final List<Integer> lineNumberList; // slicing line numbers
    protected final List<File> jarFileList; // list of jar file path
    protected final ApiSignature apiSignature; // api signature


    public CodeSlicer(File slicedFile, List<Integer> lineNumberList, List<File> jarFileList,
                      ApiSignature apiSignature) {

        this.slicedFile = slicedFile;
        this.lineNumberList = lineNumberList;
        this.apiSignature = apiSignature;
        this.jarFileList = jarFileList;
    }

    public static void initSlicingEnvironment(File jarFile) {
        initSlicingEnvironment(List.of(jarFile));
    }

    public static void initSlicingEnvironment(List<File> jarFileList) {
        if (CollUtil.isEmpty(jarFileList)) {
            log.warn("SlicingEnvironmentIsEmpty");
        }
        SootUtil.initializeSoot(jarFileList);
    }

    public abstract SlicingResult slicedCodeWithoutSyntaxCompletion();

    public abstract SlicingResult slicedCodeWithSyntaxCompletion();

}

package com.librarian.hint.extraction.slicing;

import cn.hutool.core.collection.CollUtil;
import com.librarian.brokenapi.analyzer.ApiSignature;

import java.io.File;
import java.util.List;

public class SlicingFactory {

    public static CodeSlicer getCodeSlicer(File slicedFile, List<Integer> lineNumbers, List<File> jarFileList,
                                           ApiSignature apiSignature) {

        if (CollUtil.isEmpty(lineNumbers)) {
            return null;
        }
        if (check(slicedFile, lineNumbers.get(0))) {
            return new MethodStatementSlicer(slicedFile, lineNumbers, jarFileList, apiSignature);
        } else {
            return new ClassStatementSlicer(slicedFile, lineNumbers, jarFileList, apiSignature);
        }
    }

    private static boolean check(File sourceCodeFile, Integer lineNumber) {
        return StatementLocationChecker.isLineInMethodBody(sourceCodeFile, lineNumber);
    }
}

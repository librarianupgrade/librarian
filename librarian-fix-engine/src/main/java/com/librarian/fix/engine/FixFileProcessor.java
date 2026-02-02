package com.librarian.fix.engine;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileReader;
import cn.hutool.core.io.file.FileWriter;
import com.github.difflib.algorithm.DiffException;
import com.librarian.codediff.viewer.CodeDiffPageGenerator;
import com.librarian.codediff.viewer.CodeFileDiff;
import lombok.Getter;
import lombok.Setter;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * During the fix process, code slicing is driven by line-number criteria.
 * Therefore, until the fix is fully applied, the original source files
 * must remain unchanged.
 */
@Getter
@Setter
public class FixFileProcessor implements Cloneable {

    private Map<String, File> tempFixFileMap; // absolute path of the broken code file ---> temp fix code file

    public FixFileProcessor() {
        this.tempFixFileMap = new HashMap<>();
    }

    public FixFileProcessor(Map<String, File> tempFixFileMap) {
        this.tempFixFileMap = tempFixFileMap;
    }

    public void addFixFile(String filePath, File fixFile) {
        tempFixFileMap.put(filePath, fixFile);
    }

    public File getFile(String filePath) {
        if (tempFixFileMap.containsKey(filePath)) return tempFixFileMap.get(filePath);
        else return FileUtil.file(filePath);
    }

    public File getFile(File file) {
        return getFile(file.getAbsolutePath());
    }

    public void applyFixChange() {
        for (Map.Entry<String, File> entry : tempFixFileMap.entrySet()) {
            String filePath = entry.getKey();
            File fixFile = entry.getValue();
            String fixFileContent = new FileReader(fixFile).readString();
            new FileWriter(filePath).write(fixFileContent);
        }
    }

    public File generateFixDiff(File outputFile) {
        List<CodeFileDiff> codeFileDiffList = new ArrayList<>();
        for (Map.Entry<String, File> entry : tempFixFileMap.entrySet()) {
            String filePath = entry.getKey();
            File fixFile = entry.getValue();
            String originalCode = new FileReader(filePath).readString();
            String fixCode = new FileReader(fixFile).readString();
            CodeFileDiff codeFileDiff = new CodeFileDiff(filePath, originalCode, fixCode);
            codeFileDiffList.add(codeFileDiff);
        }

        try {
            return CodeDiffPageGenerator.generateDiffPage(codeFileDiffList, outputFile);
        } catch (DiffException | IOException e) {
            return outputFile;
        }
    }

    @Override
    public FixFileProcessor clone() {
        try {
            super.clone();
        } catch (CloneNotSupportedException ignored) {
        }
        return new FixFileProcessor(this.tempFixFileMap);
    }
}

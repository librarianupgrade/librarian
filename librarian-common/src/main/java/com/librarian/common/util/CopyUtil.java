package com.librarian.common.util;

import cn.hutool.core.io.FileUtil;

import java.io.File;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CopyUtil {

    private static final Integer MAX_THREAD = 70;

    public static void batchCopy(List<File> jarFileList, File targetCopyDir) {
        FileUtil.mkdir(targetCopyDir);
        if (jarFileList == null || jarFileList.isEmpty()) return;

        ExecutorService executorService = Executors.newFixedThreadPool(Math.min(jarFileList.size(), MAX_THREAD));
        try {
            List<Callable<Void>> tasks = jarFileList.stream()
                    .map(file -> (Callable<Void>) () -> {
                        try {
                            File targetFile = new File(targetCopyDir, file.getName());
                            FileUtil.copy(file, targetFile, true);
                        } catch (Exception ignored) {
                        }
                        return null;
                    })
                    .toList();
            executorService.invokeAll(tasks);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            executorService.shutdown();
        }
    }

    public static void copyDirectory(File sourceDir, File targetDir) {
        if (!sourceDir.exists() || !sourceDir.isDirectory()) {
            throw new IllegalArgumentException("sourceDir must be an existing directory: " + sourceDir);
        }

        if (!targetDir.exists()) {
            FileUtil.mkdir(targetDir);
        }

        List<File> allFiles = FileUtil.loopFiles(sourceDir);

        int poolSize = Integer.min(Runtime.getRuntime().availableProcessors(), MAX_THREAD);
        ExecutorService executorService = Executors.newFixedThreadPool(poolSize);

        try {
            List<Callable<Void>> tasks = allFiles.stream()
                    .map(srcFile -> (Callable<Void>) () -> {
                        try {
                            String relativePath = FileUtil.subPath(sourceDir.getAbsolutePath(), srcFile.getAbsolutePath());
                            File destFile = new File(targetDir, relativePath);
                            FileUtil.mkdir(destFile.getParentFile());
                            FileUtil.copy(srcFile, destFile, true);
                        } catch (Exception ignored) {
                        }
                        return null;
                    })
                    .toList();

            executorService.invokeAll(tasks);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            executorService.shutdown();
        }
    }
}

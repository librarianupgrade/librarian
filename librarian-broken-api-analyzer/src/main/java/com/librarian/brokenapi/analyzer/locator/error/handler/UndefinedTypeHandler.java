package com.librarian.brokenapi.analyzer.locator.error.handler;

import cn.hutool.core.util.StrUtil;
import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.common.util.JDTUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.io.File;
import java.util.List;

public class UndefinedTypeHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the class name, not the fully qualified class name, e.g., FIXSession, DockerClient.BuildParameter
        // String className = arguments.get(0);
        List<String> split = StrUtil.split(arguments.get(0), ".");
        String simpleClassName = split.get(0);

        // find the undefined type in import
        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();

        File codeFile = brokenApi.getCodeFile();
        List<String> importList = JDTUtil.getImports(codeFile);
        for (String importContent : importList) {
            if (ClassUtil.isEqualUnsafe(simpleClassName, importContent)) {
                String qualifiedClassName = getClassName(importContent, simpleClassName, split);
                DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(qualifiedClassName);
                if (dependencyNode != null) {
                    ApiSignature apiSignature = new ApiSignature();
                    apiSignature.setClassName(qualifiedClassName);
                    apiSignature.setBrokenApiType(ApiTypeEnum.CLASS);
                    brokenApi.setApiSignature(apiSignature);
                    return dependencyNode;
                }
            }
        }

        String packageName = JDTUtil.getPackageName(codeFile);
        String qualifiedClassName = packageName + "." + simpleClassName;
        DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(qualifiedClassName);
        if (dependencyNode != null) {
            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(qualifiedClassName);
            apiSignature.setBrokenApiType(ApiTypeEnum.CLASS);
            brokenApi.setApiSignature(apiSignature);
            return dependencyNode;
        }
        return null;
    }

    private String getClassName(String importContent, String simpleClassName, List<String> splitedClassNameList) {
        String replace = importContent.replace("*", simpleClassName);
        List<String> split = StrUtil.split(replace, ".");
        split.remove(split.size() - 1);
        split.addAll(splitedClassNameList);
        return String.join(".", split);
    }
}

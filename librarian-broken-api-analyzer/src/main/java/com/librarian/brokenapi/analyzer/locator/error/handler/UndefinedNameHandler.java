package com.librarian.brokenapi.analyzer.locator.error.handler;

import cn.hutool.core.util.StrUtil;
import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyInvocationVisitor;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyVisitor;
import com.librarian.brokenapi.analyzer.visitor.context.MethodInvocationContext;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.common.util.JDTUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.io.File;
import java.util.List;

public class UndefinedNameHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        Integer errorLineNumber = brokenApi.getErrorLineNumber();
        List<String> arguments = brokenApi.getArguments();
        // the name of undefined symbol
        String undefinedName = arguments.get(0);

        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();

        // if the undefined name is in import
        String simpleClassName = StrUtil.split(undefinedName, ".").get(0);
        File codeFile = brokenApi.getCodeFile();
        List<String> importList = JDTUtil.getImports(codeFile);
        for (String importContent : importList) {
            if (ClassUtil.isEqualUnsafe(simpleClassName, importContent)) {
                String className = importContent.replace("*", simpleClassName);
                DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(className);
                if (dependencyNode != null) {
                    ApiSignature apiSignature = new ApiSignature();
                    apiSignature.setClassName(className);
                    apiSignature.setBrokenApiType(ApiTypeEnum.CLASS);
                    brokenApi.setApiSignature(apiSignature);
                    return dependencyNode;
                }
            }
        }

        // if the undefined name is in method invocation (Field Name)
        MethodBodyInvocationVisitor invocationVisitor = new MethodBodyInvocationVisitor();
        brokenApi.getOldAST().accept(new MethodBodyVisitor(errorLineNumber, invocationVisitor));
        List<MethodInvocationContext> invocationContextList = invocationVisitor.getInvocationContextList();
        for (MethodInvocationContext methodInvocationContext : invocationContextList) {
            if (methodInvocationContext.getStartLineNumber() <= errorLineNumber
                    && methodInvocationContext.getEndLineNumber() >= errorLineNumber && undefinedName.equals(methodInvocationContext.getBaseObjectName())) {
                String belongedClassName = methodInvocationContext.getBelongedClassName();
                DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(belongedClassName);
                if (dependencyNode != null) {
                    ApiSignature apiSignature = new ApiSignature();
                    apiSignature.setClassName(belongedClassName);
                    apiSignature.setFieldName(undefinedName);
                    apiSignature.setBrokenApiType(ApiTypeEnum.FIELD);
                    brokenApi.setApiSignature(apiSignature);
                    return dependencyNode;
                }
            }
        }

        return null;
    }
}

package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyInvocationVisitor;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyVisitor;
import com.librarian.brokenapi.analyzer.visitor.context.MethodInvocationContext;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class UndefinedMethodHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        Integer errorLineNumber = brokenApi.getErrorLineNumber();
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is a class name
        // arguments[1] is the method name
        // arguments[2] is the method's parameter list
        String className = ClassUtil.removeGenericType(arguments.get(0));
        String methodName = arguments.get(1);
        List<String> paramList = ClassUtil.parseParamTypeList(arguments.get(2));

        // if the method is existed in old version
        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
        DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(className);
        if (dependencyNode != null) {
            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(className);
            apiSignature.setMethodName(methodName);
            apiSignature.setMethodParamList(paramList);
            apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
            brokenApi.setApiSignature(apiSignature);
            return dependencyNode;
        }

        // if the method is existed in new version
        DependencyProperty newDependencyProperty = brokenApi.getNewTreeResolver().getDependencyProperty();
        dependencyNode = newDependencyProperty.getDependencyNodeByClassName(className);
        if (dependencyNode != null) {
            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(className);
            apiSignature.setMethodName(methodName);
            apiSignature.setMethodParamList(paramList);
            apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
            brokenApi.setApiSignature(apiSignature);
            return dependencyNode;
        }

        // if the class name of the ambiguous method is wrong reported by JDT
        MethodBodyInvocationVisitor invocationVisitor = new MethodBodyInvocationVisitor();
        brokenApi.getOldAST().accept(new MethodBodyVisitor(errorLineNumber, invocationVisitor));
        List<MethodInvocationContext> invocationContextList = invocationVisitor.getInvocationContextList();
        for (MethodInvocationContext invocationContext : invocationContextList) {
            if (invocationContext.getStartLineNumber() <= errorLineNumber && invocationContext.getEndLineNumber() >= errorLineNumber
                    && methodName.equals(invocationContext.getMethodName())) {
                String belongedClassName = invocationContext.getBelongedClassName();
                dependencyNode = dependencyProperty.getDependencyNodeByClassName(belongedClassName);
                if (dependencyNode != null) {
                    ApiSignature apiSignature = new ApiSignature();
                    apiSignature.setClassName(className);
                    apiSignature.setMethodName(methodName);
                    apiSignature.setMethodParamList(paramList);
                    apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
                    brokenApi.setApiSignature(apiSignature);
                    return dependencyNode;
                }
            }
        }
        return null;
    }
}

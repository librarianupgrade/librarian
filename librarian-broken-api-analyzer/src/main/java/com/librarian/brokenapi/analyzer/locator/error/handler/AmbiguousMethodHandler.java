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

public class AmbiguousMethodHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        Integer errorLineNumber = brokenApi.getErrorLineNumber();
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the class name of the method
        // arguments[1] is the method name
        // arguments[2] is the list of parameters.
        String className = ClassUtil.removeGenericType(arguments.get(0));
        String methodName = arguments.get(1);

        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
        DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(className);
        if (dependencyNode != null) {
            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(className);
            apiSignature.setMethodName(methodName);
            List<String> paramList = ClassUtil.parseParamTypeList(arguments.get(1));
            apiSignature.setMethodParamList(paramList);
            apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
            brokenApi.setApiSignature(apiSignature);
            return dependencyNode;
        }

        // if the class name of the ambiguous method is wrong reported by JDT
        MethodBodyInvocationVisitor invocationVisitor = new MethodBodyInvocationVisitor();
        MethodBodyVisitor bodyVisitor = new MethodBodyVisitor(errorLineNumber, invocationVisitor);
        brokenApi.getOldAST().accept(bodyVisitor);

        List<MethodInvocationContext> invocationContextList = invocationVisitor.getInvocationContextList();
        for (MethodInvocationContext methodInvocationContext : invocationContextList) {
            if (methodInvocationContext.getStartLineNumber() >= errorLineNumber && errorLineNumber <= methodInvocationContext.getEndLineNumber()
                    && methodName.equals(methodInvocationContext.getMethodName())) {
                String belongedClassName = methodInvocationContext.getBelongedClassName();

                ApiSignature apiSignature = new ApiSignature();
                apiSignature.setClassName(belongedClassName);
                apiSignature.setMethodName(methodName);
                List<String> paramList = ClassUtil.parseParamTypeList(arguments.get(1));
                apiSignature.setMethodParamList(paramList);
                apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
                brokenApi.setApiSignature(apiSignature);

                return dependencyProperty.getDependencyNodeByClassName(belongedClassName);
            }
        }
        return null;
    }
}

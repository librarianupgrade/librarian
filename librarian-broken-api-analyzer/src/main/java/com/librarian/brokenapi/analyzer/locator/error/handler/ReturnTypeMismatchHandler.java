package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyReturnVisitor;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyVisitor;
import com.librarian.brokenapi.analyzer.visitor.MethodDetailsVisitor;
import com.librarian.brokenapi.analyzer.visitor.context.MethodDetailsContext;
import com.librarian.brokenapi.analyzer.visitor.context.MethodInvocationContext;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class ReturnTypeMismatchHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        Integer errorLineNumber = brokenApi.getErrorLineNumber();

        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the class name of actual return value
        // arguments[1] is the class name of expected return value
        MethodDetailsVisitor methodDetailsVisitor = new MethodDetailsVisitor(errorLineNumber);
        brokenApi.getNewAST().accept(methodDetailsVisitor);
        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();

        // if is the problem of the method itself
        List<MethodDetailsContext> detailsContextList = methodDetailsVisitor.getDetailsContextList();
        for (MethodDetailsContext detailsContext : detailsContextList) {
            String belongedClassName = detailsContext.getBelongedClassName();
            DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(belongedClassName);
            if (dependencyNode != null) {
                ApiSignature apiSignature = new ApiSignature();
                apiSignature.setClassName(belongedClassName);
                apiSignature.setMethodName(detailsContext.getMethodName());
                apiSignature.setMethodParamList(detailsContext.getParamTypeList());
                apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
                brokenApi.setApiSignature(apiSignature);
                return dependencyNode;
            }
        }

        // if is the problem of the return value TODO
        MethodBodyReturnVisitor methodBodyReturnVisitor = new MethodBodyReturnVisitor();
        brokenApi.getNewAST().accept(new MethodBodyVisitor(errorLineNumber, methodBodyReturnVisitor));
        MethodInvocationContext invocationContext = methodBodyReturnVisitor.getInvocationContext();
        String belongedClassName = invocationContext.getBelongedClassName();
        DependencyProperty newDependencyProperty = brokenApi.getNewTreeResolver().getDependencyProperty();
        DependencyNode dependencyNode = newDependencyProperty.getDependencyNodeByClassName(belongedClassName);
        if (dependencyNode != null) {
            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(belongedClassName);
            apiSignature.setMethodName(invocationContext.getMethodName());
            apiSignature.setMethodParamList(invocationContext.getParameterList());
            apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
            brokenApi.setApiSignature(apiSignature);
            return dependencyNode;
        }
        return null;
    }
}

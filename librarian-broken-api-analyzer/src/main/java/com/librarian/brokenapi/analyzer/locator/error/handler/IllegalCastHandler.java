package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyInvocationVisitor;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyVisitor;
import com.librarian.brokenapi.analyzer.visitor.context.MethodInvocationContext;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;
import java.util.Objects;

public class IllegalCastHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        Integer lineNumber = brokenApi.getErrorLineNumber();

        MethodBodyInvocationVisitor oldInvocationVisitor = new MethodBodyInvocationVisitor();
        MethodBodyVisitor oldBodyVisitor = new MethodBodyVisitor(lineNumber, oldInvocationVisitor);
        brokenApi.getOldAST().accept(oldBodyVisitor);

        MethodBodyInvocationVisitor newInvocationVisitor = new MethodBodyInvocationVisitor();
        MethodBodyVisitor newBodyVisitor = new MethodBodyVisitor(lineNumber, newInvocationVisitor);
        brokenApi.getNewAST().accept(newBodyVisitor);

        List<MethodInvocationContext> oldInvocationContextList = oldInvocationVisitor.getInvocationContextList();
        List<MethodInvocationContext> newInvocationContextList = newInvocationVisitor.getInvocationContextList();

        if (oldInvocationContextList.size() == newInvocationContextList.size()) {
            for (int i = 0; i < oldInvocationContextList.size(); i++) {
                MethodInvocationContext oldInvocationContext = oldInvocationContextList.get(i);
                if (oldInvocationContext.getStartLineNumber() >= lineNumber && lineNumber <= oldInvocationContext.getEndLineNumber()) {
                    MethodInvocationContext newInvocationContext = newInvocationContextList.get(i);
                    // if the return type of the method is changed during library upgrade, then it will cause illegal cast
                    if (!Objects.equals(oldInvocationContext.getReturnTypeClassName(), newInvocationContext.getReturnTypeClassName())) {
                        String belongedClassName = oldInvocationContext.getBelongedClassName();
                        String methodName = oldInvocationContext.getMethodName();
                        List<String> parameterList = oldInvocationContext.getParameterList();

                        ApiSignature apiSignature = new ApiSignature();
                        apiSignature.setClassName(belongedClassName);
                        apiSignature.setMethodName(methodName);
                        apiSignature.setMethodParamList(parameterList);
                        apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
                        brokenApi.setApiSignature(apiSignature);

                        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
                        return dependencyProperty.getDependencyNodeByClassName(belongedClassName);
                    }
                }
            }
        }

        return null;
    }
}

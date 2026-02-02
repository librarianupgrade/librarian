package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyInvocationVisitor;
import com.librarian.brokenapi.analyzer.visitor.TryBlockVisitor;
import com.librarian.brokenapi.analyzer.visitor.context.MethodInvocationContext;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class UnreachableCatchHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        Integer lineNumber = brokenApi.getErrorLineNumber();
        List<String> arguments = brokenApi.getArguments();

        // the class name of exception
        String exceptionClassName = arguments.get(0);

        MethodBodyInvocationVisitor oldInvocationVisitor = new MethodBodyInvocationVisitor();
        brokenApi.getOldAST().accept(new TryBlockVisitor(lineNumber, oldInvocationVisitor));

        MethodBodyInvocationVisitor newInvocationVisitor = new MethodBodyInvocationVisitor();
        brokenApi.getNewAST().accept(new TryBlockVisitor(lineNumber, newInvocationVisitor));

        List<MethodInvocationContext> oldInvocationContextList = oldInvocationVisitor.getInvocationContextList();
        List<MethodInvocationContext> newInvocationContextList = newInvocationVisitor.getInvocationContextList();

        if (oldInvocationContextList.size() == newInvocationContextList.size()) {
            for (int i = 0; i < oldInvocationContextList.size(); i++) {
                MethodInvocationContext oldInvocationContext = oldInvocationContextList.get(i);
                MethodInvocationContext newInvocationContext = newInvocationContextList.get(i);
                if (isRemoveTheException(oldInvocationContext.getMethodExceptions(), newInvocationContext.getMethodExceptions(), exceptionClassName)) {
                    String belongedClassName = oldInvocationContext.getBelongedClassName();
                    DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
                    DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(belongedClassName);
                    if (dependencyNode != null) {
                        ApiSignature apiSignature = new ApiSignature();
                        apiSignature.setClassName(oldInvocationContext.getBelongedClassName());
                        apiSignature.setMethodName(oldInvocationContext.getMethodName());
                        apiSignature.setMethodParamList(oldInvocationContext.getParameterList());
                        apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
                        brokenApi.setApiSignature(apiSignature);
                        return dependencyNode;
                    }
                }
            }
        }
        return null;
    }

    private boolean isRemoveTheException(List<String> previousExceptionList, List<String> currentExceptionList, String exceptionName) {
        return previousExceptionList.contains(exceptionName) && !currentExceptionList.contains(exceptionName);
    }
}

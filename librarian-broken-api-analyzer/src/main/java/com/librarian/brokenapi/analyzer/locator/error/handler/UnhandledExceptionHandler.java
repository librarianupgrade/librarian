package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyInvocationVisitor;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyVisitor;
import com.librarian.brokenapi.analyzer.visitor.context.MethodInvocationContext;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.maven.dependency.DependencyNode;
import org.eclipse.jdt.core.dom.CompilationUnit;

import java.util.List;

public class UnhandledExceptionHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the class name of the exception
        String needHandledException = arguments.get(0);

        Integer lineNumber = brokenApi.getErrorLineNumber();
        MethodBodyInvocationVisitor invocationVisitor = new MethodBodyInvocationVisitor();
        MethodBodyVisitor methodBodyVisitor = new MethodBodyVisitor(lineNumber, invocationVisitor);

        CompilationUnit newAST = brokenApi.getNewAST();
        newAST.accept(methodBodyVisitor);
        List<MethodInvocationContext> invocationContextList = invocationVisitor.getInvocationContextList();

        for (MethodInvocationContext context : invocationContextList) {
            if (context.getStartLineNumber() >= lineNumber && lineNumber <= context.getEndLineNumber()) {
                List<String> methodExceptions = context.getMethodExceptions();
                if (isMatchedException(needHandledException, methodExceptions)) {
                    String belongedClassName = context.getBelongedClassName();
                    DependencyNode dependencyNode = brokenApi.getOldTreeResolver().getDependencyProperty().getDependencyNodeByClassName(belongedClassName);
                    if (dependencyNode != null) {
                        ApiSignature apiSignature = new ApiSignature();
                        apiSignature.setClassName(belongedClassName);
                        apiSignature.setMethodName(context.getMethodName());
                        apiSignature.setMethodParamList(context.getParameterList());
                        apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
                        brokenApi.setApiSignature(apiSignature);
                    }
                }
            }
        }

        return null;
    }

    private boolean isMatchedException(String needHandledException, List<String> exceptionList) {
        for (String exceptionName : exceptionList) {
            if (needHandledException.contains(exceptionName)) return true;
        }
        return false;
    }
}

package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyAssignmentVisitor;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyInvocationVisitor;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyVisitor;
import com.librarian.brokenapi.analyzer.visitor.context.FieldUsageContext;
import com.librarian.brokenapi.analyzer.visitor.context.MethodInvocationContext;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class TypeMismatchHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        Integer errorLineNumber = brokenApi.getErrorLineNumber();
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the expected provided class name
        // arguments[1] is the actual theoretical class name
        String exceptedClassName = arguments.get(0);
        String actualClassName = arguments.get(1);

        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();

        // if the type mismatch occur in return value of the method
        MethodBodyInvocationVisitor oldInvocationVisitor = new MethodBodyInvocationVisitor();
        MethodBodyInvocationVisitor newInvocationVisitor = new MethodBodyInvocationVisitor();

        brokenApi.getOldAST().accept(new MethodBodyVisitor(errorLineNumber, oldInvocationVisitor));
        brokenApi.getNewAST().accept(new MethodBodyVisitor(errorLineNumber, newInvocationVisitor));

        List<MethodInvocationContext> oldInvocationContextList = oldInvocationVisitor.getInvocationContextList();
        List<MethodInvocationContext> newInvocationContextList = newInvocationVisitor.getInvocationContextList();

        if (oldInvocationContextList.size() == newInvocationContextList.size()) {
            for (int i = 0; i < oldInvocationContextList.size(); i++) {
                MethodInvocationContext oldInvocationContext = oldInvocationContextList.get(i);
                if (oldInvocationContext.getStartLineNumber() <= errorLineNumber && errorLineNumber <= oldInvocationContext.getEndLineNumber()) {
                    MethodInvocationContext newInvocationContext = newInvocationContextList.get(i);
                    if (actualClassName.equals(oldInvocationContext.getReturnTypeClassName()) && exceptedClassName.equals(newInvocationContext.getReturnTypeClassName())) {
                        String belongedClassName = oldInvocationContext.getBelongedClassName();
                        DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(belongedClassName);

                        ApiSignature apiSignature = new ApiSignature();
                        apiSignature.setClassName(belongedClassName);
                        apiSignature.setMethodName(oldInvocationContext.getMethodName());
                        apiSignature.setMethodParamList(oldInvocationContext.getParameterList());
                        apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
                        brokenApi.setApiSignature(apiSignature);
                        return dependencyNode;
                    }
                }
            }
        }

        // if the type mismatch occur in assignment
        MethodBodyAssignmentVisitor methodBodyAssignmentVisitor = new MethodBodyAssignmentVisitor(errorLineNumber);
        brokenApi.getOldAST().accept(new MethodBodyVisitor(errorLineNumber, methodBodyAssignmentVisitor));
        FieldUsageContext fieldUsageContext = methodBodyAssignmentVisitor.getFieldUsageContext();
        String belongedClassName = fieldUsageContext.getBelongedClassName();
        DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(belongedClassName);
        ApiSignature apiSignature = new ApiSignature();
        apiSignature.setClassName(belongedClassName);
        // TODO
        apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
        brokenApi.setApiSignature(apiSignature);
        return dependencyNode;
    }
}

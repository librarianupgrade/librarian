package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.MethodDetailsVisitor;
import com.librarian.brokenapi.analyzer.visitor.context.MethodDetailsContext;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class MethodReturnsVoidHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        Integer lineNumber = brokenApi.getErrorLineNumber();
        List<String> arguments = brokenApi.getArguments();
        // arguments is a empty list

        MethodDetailsVisitor methodDetailsVisitor = new MethodDetailsVisitor(lineNumber);
        brokenApi.getNewAST().accept(methodDetailsVisitor);

        List<MethodDetailsContext> detailsContextList = methodDetailsVisitor.getDetailsContextList();
        for (MethodDetailsContext detailsContext : detailsContextList) {
            String belongedClassName = detailsContext.getBelongedClassName();
            DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
            DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(belongedClassName);
            if (dependencyNode != null) {
                ApiSignature apiSignature = new ApiSignature();
                apiSignature.setClassName(belongedClassName);
                apiSignature.setMethodName(detailsContext.getMethodName());
                apiSignature.setMethodParamList(detailsContext.getParamTypeList());
                apiSignature.setBrokenApiType(ApiTypeEnum.ABSTRACT_METHOD);
                brokenApi.setApiSignature(apiSignature);
                return dependencyNode;
            }
        }
        return null;
    }
}

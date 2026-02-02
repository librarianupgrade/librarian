package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.SuperClassVisitor;
import com.librarian.brokenapi.analyzer.visitor.context.SuperClassContext;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class MethodMustOverrideOrImplementHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the method name
        // arguments[1] is the method's parameter list
        // arguments[2] is the class name of the method
        String methodName = arguments.get(0);
        List<String> paramList = ClassUtil.parseParamTypeList(arguments.get(1));
        String className = ClassUtil.removeGenericType(arguments.get(2));

        // if the class name is the class of abstracted method which belonged to
        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
        DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(className);
        if (dependencyNode != null && dependencyNode != DependencyNode.SELF) {
            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(className);
            apiSignature.setMethodName(methodName);
            apiSignature.setMethodParamList(paramList);
            apiSignature.setBrokenApiType(ApiTypeEnum.ABSTRACT_METHOD);
            brokenApi.setApiSignature(apiSignature);
            return dependencyNode;
        }

        // if the class name is not the class of abstracted method which belonged to, then we direct search the super class
        SuperClassVisitor superClassVisitor = new SuperClassVisitor(className);
        brokenApi.getOldAST().accept(superClassVisitor);
        SuperClassContext superClassContext = superClassVisitor.getSuperClassContext();
        String superClassName = superClassContext.getSuperClassName();
        if (superClassName != null) {
            superClassName = ClassUtil.removeGenericType(superClassContext.getSuperClassName());
            dependencyNode = dependencyProperty.getDependencyNodeByClassName(superClassName);
            if (dependencyNode != null) {
                ApiSignature apiSignature = new ApiSignature();
                apiSignature.setClassName(superClassName);
                apiSignature.setMethodName(methodName);
                apiSignature.setMethodParamList(paramList);
                apiSignature.setBrokenApiType(ApiTypeEnum.ABSTRACT_METHOD);
                brokenApi.setApiSignature(apiSignature);
                return dependencyNode;
            }
        }
        return null;
    }
}

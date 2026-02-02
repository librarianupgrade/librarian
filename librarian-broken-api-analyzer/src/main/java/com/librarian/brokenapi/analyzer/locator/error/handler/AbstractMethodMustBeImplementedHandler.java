package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class AbstractMethodMustBeImplementedHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the method name
        // arguments[1] is the method parameter list
        // arguments[2] is the class to which the abstract method belongs
        // arguments[3] is the current class name which not implement the abstract method
        String methodName = arguments.get(0);
        String className = ClassUtil.removeGenericType(arguments.get(2));
        List<String> paramList = ClassUtil.parseParamTypeList(arguments.get(1));

        ApiSignature apiSignature = new ApiSignature();
        apiSignature.setMethodName(methodName);
        apiSignature.setMethodParamList(paramList);
        apiSignature.setClassName(className);
        apiSignature.setBrokenApiType(ApiTypeEnum.ABSTRACT_METHOD);
        brokenApi.setApiSignature(apiSignature);

        // if the class is in the old version
        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
        DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(className);
        if (dependencyNode != null) return dependencyNode;

        // if the class is in the new version
        DependencyProperty newDependencyProperty = brokenApi.getNewTreeResolver().getDependencyProperty();
        return newDependencyProperty.getDependencyNodeByClassName(className);
    }
}

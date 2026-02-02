package com.librarian.brokenapi.analyzer.locator.deprecation.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.deprecation.DeprecationHandler;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class UsingDeprecatedMethodHandler implements DeprecationHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        // arguments[0] is the class name
        // arguments[1] is the method name
        // arguments[2] is the parameter list
        List<String> arguments = brokenApi.getArguments();
        String className = ClassUtil.removeGenericType(arguments.get(0));
        String methodName = arguments.get(1);
        List<String> paramList = ClassUtil.parseParamTypeList(arguments.get(2));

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
        return null;
    }
}

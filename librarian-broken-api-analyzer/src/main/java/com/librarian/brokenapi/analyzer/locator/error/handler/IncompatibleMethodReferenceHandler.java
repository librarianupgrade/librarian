package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class IncompatibleMethodReferenceHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the method name, arguments[1] is the method's parameter list,
        // arguments[2] is the class name of the method, arguments[3] is the class name of expected return value of the method,
        // arguments[4] is the class name of actual return value of the method
        String className = ClassUtil.removeGenericType(arguments.get(2));
        String methodName = arguments.get(0);
        List<String> paramList = ClassUtil.parseParamTypeList(arguments.get(1));

        ApiSignature apiSignature = new ApiSignature();
        apiSignature.setClassName(className);
        apiSignature.setMethodName(methodName);
        apiSignature.setMethodParamList(paramList);
        apiSignature.setBrokenApiType(ApiTypeEnum.METHOD);
        brokenApi.setApiSignature(apiSignature);

        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
        return dependencyProperty.getDependencyNodeByClassName(className);
    }
}

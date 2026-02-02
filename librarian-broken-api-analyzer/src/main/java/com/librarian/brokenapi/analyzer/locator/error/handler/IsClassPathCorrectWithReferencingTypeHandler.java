package com.librarian.brokenapi.analyzer.locator.error.handler;


import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class IsClassPathCorrectWithReferencingTypeHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the class being received
        // arguments[1] is the referencing class
        String className = ClassUtil.removeGenericType(arguments.get(0));

        ApiSignature apiSignature = new ApiSignature();
        apiSignature.setClassName(className);
        apiSignature.setBrokenApiType(ApiTypeEnum.CLASS);
        brokenApi.setApiSignature(apiSignature);

        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
        return dependencyProperty.getDependencyNodeByClassName(className);
    }
}

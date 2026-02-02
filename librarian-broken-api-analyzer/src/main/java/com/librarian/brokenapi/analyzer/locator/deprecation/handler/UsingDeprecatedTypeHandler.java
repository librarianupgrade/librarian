package com.librarian.brokenapi.analyzer.locator.deprecation.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.deprecation.DeprecationHandler;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class UsingDeprecatedTypeHandler implements DeprecationHandler {
    @Override
    public DependencyNode handle(BrokenApi deprecationResult) {
        // arguments[0] is the class name
        List<String> arguments = deprecationResult.getArguments();
        String className = ClassUtil.removeGenericType(arguments.get(0));
        DependencyProperty dependencyProperty = deprecationResult.getOldTreeResolver().getDependencyProperty();
        DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(className);
        if (dependencyNode != null) {
            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(className);
            apiSignature.setBrokenApiType(ApiTypeEnum.CLASS);
            deprecationResult.setApiSignature(apiSignature);
            return dependencyNode;
        }
        return null;
    }
}

package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class NotVisibleFieldHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the field name
        // arguments[1] is the class name to which the field belongs
        String fieldName = arguments.get(0);
        String className = ClassUtil.removeGenericType(arguments.get(1));

        // if the class name existed in old version
        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
        DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(className);
        if (dependencyNode != null) {
            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(className);
            apiSignature.setFieldName(fieldName);
            apiSignature.setBrokenApiType(ApiTypeEnum.FIELD);
            brokenApi.setApiSignature(apiSignature);
            return dependencyNode;
        }

        // if the class name existed in new version
        DependencyProperty newDependencyProperty = brokenApi.getNewTreeResolver().getDependencyProperty();
        dependencyNode = newDependencyProperty.getDependencyNodeByClassName(className);
        if (dependencyNode != null) {
            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(className);
            apiSignature.setFieldName(fieldName);
            apiSignature.setBrokenApiType(ApiTypeEnum.FIELD);
            brokenApi.setApiSignature(apiSignature);
            return dependencyNode;
        }

        return null;
    }
}

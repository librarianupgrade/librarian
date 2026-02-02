package com.librarian.brokenapi.analyzer.locator.deprecation.handler;

import cn.hutool.core.util.StrUtil;
import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.deprecation.DeprecationHandler;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;


import java.util.List;

public class UsingDeprecatedConstructorHandler implements DeprecationHandler {

    @Override
    public DependencyNode handle(BrokenApi deprecationResult) {
        // arguments[0] is the class name
        // arguments[1] is the parameter list
        List<String> arguments = deprecationResult.getArguments();
        String className = ClassUtil.removeGenericType(arguments.get(0));
        List<String> paramList = ClassUtil.parseParamTypeList(arguments.get(1));

        DependencyProperty dependencyProperty = deprecationResult.getOldTreeResolver().getDependencyProperty();
        DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(className);
        if (dependencyNode != null) {
            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(className);
            String simpleName = StrUtil.subAfter(className, ".", true);
            apiSignature.setMethodName(simpleName);
            apiSignature.setMethodParamList(paramList);
            apiSignature.setBrokenApiType(ApiTypeEnum.CONSTRUCTOR);
            deprecationResult.setApiSignature(apiSignature);
            return dependencyNode;
        }
        return null;
    }
}

package com.librarian.brokenapi.analyzer.locator.error.handler;

import cn.hutool.core.util.StrUtil;
import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class UndefinedConstructorInDefaultConstructorHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is a class name
        // arguments[1] is a parameter list of the constructor
        String className = ClassUtil.removeGenericType(arguments.get(0));
        List<String> paramList = ClassUtil.parseParamTypeList(arguments.get(1));

        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
        DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(className);
        if (dependencyNode != null) {
            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(className);
            String simpleName = StrUtil.subAfter(className, ".", true);
            apiSignature.setMethodName(simpleName);
            apiSignature.setMethodParamList(paramList);
            apiSignature.setBrokenApiType(ApiTypeEnum.CONSTRUCTOR);
            brokenApi.setApiSignature(apiSignature);
            return dependencyNode;
        }
        return null;
    }
}

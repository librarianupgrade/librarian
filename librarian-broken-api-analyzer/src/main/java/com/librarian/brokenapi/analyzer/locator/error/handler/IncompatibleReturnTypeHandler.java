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

public class IncompatibleReturnTypeHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the complete method signature,
        // e.g., org.apache.hadoop.hive.ql.io.HiveOutputFormat.getHiveRecordWriter(JobConf, Path, Class, boolean, Properties, Progressable)
        String methodSignature = arguments.get(0);


        String fullMethodName = StrUtil.subBefore(methodSignature, "(", false);

        String className = StrUtil.subBefore(fullMethodName, ".", true);
        String methodName = StrUtil.subAfter(fullMethodName, ".", true);
        String paramsStr = StrUtil.subBetween(methodSignature, "(", ")");
        List<String> paramList = ClassUtil.parseParamTypeList(paramsStr);

        ApiSignature apiSignature = new ApiSignature();
        apiSignature.setClassName(className);
        apiSignature.setMethodName(methodName);
        apiSignature.setMethodParamList(paramList);
        apiSignature.setBrokenApiType(ApiTypeEnum.ABSTRACT_METHOD);
        brokenApi.setApiSignature(apiSignature);

        List<String> split = StrUtil.split(methodSignature, '.');
        split.remove(split.size() - 1); // remove the method part
        className = ClassUtil.removeGenericType(StrUtil.join(".", split));
        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
        return dependencyProperty.getDependencyNodeByClassName(className);
    }
}

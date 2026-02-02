package com.librarian.brokenapi.analyzer.locator.error.handler;

import cn.hutool.core.util.StrUtil;
import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.SuperClassVisitor;
import com.librarian.brokenapi.analyzer.visitor.context.FieldDetailsContext;
import com.librarian.brokenapi.analyzer.visitor.context.SuperClassContext;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.common.util.JDTUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.io.File;
import java.util.List;
import java.util.Objects;

public class UnresolvedVariableHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        Integer errorLineNumber = brokenApi.getErrorLineNumber();
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the name of unresolved variable name
        String variableName = arguments.get(0);
        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();

        // if the unresolved variable is existing in super class
        SuperClassVisitor superClassVisitor = new SuperClassVisitor();
        brokenApi.getOldAST().accept(superClassVisitor);
        SuperClassContext superClassContext = superClassVisitor.getSuperClassContext();
        List<FieldDetailsContext> fieldDetailsContextList = superClassContext.getFieldNameList();
        for (FieldDetailsContext fieldDetailsContext : fieldDetailsContextList) {
            if (Objects.equals(variableName, fieldDetailsContext.getFieldName())) {
                String superClassName = ClassUtil.removeGenericType(superClassContext.getSuperClassName());
                DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(superClassName);
                if (dependencyNode != null) {
                    ApiSignature apiSignature = new ApiSignature();
                    apiSignature.setClassName(superClassName);
                    apiSignature.setFieldName(variableName);
                    apiSignature.setBrokenApiType(ApiTypeEnum.FIELD);
                    brokenApi.setApiSignature(apiSignature);
                    return dependencyNode;
                }
            }
        }

        // if the unresolved variable is existing in import
        String simpleClassName = StrUtil.split(variableName, ".").get(0);
        File codeFile = brokenApi.getCodeFile();
        List<String> importList = JDTUtil.getImports(codeFile);
        for (String importContent : importList) {
            if (ClassUtil.isEqualUnsafe(simpleClassName, importContent)) {
                String className = importContent.replace("*", simpleClassName);
                DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(className);
                if (dependencyNode != null) {
                    ApiSignature apiSignature = new ApiSignature();
                    apiSignature.setClassName(className);
                    apiSignature.setBrokenApiType(ApiTypeEnum.CLASS);
                    brokenApi.setApiSignature(apiSignature);
                    return dependencyNode;
                }
            }
        }
        return null;
    }
}

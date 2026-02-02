package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyClassUsageVisitor;
import com.librarian.brokenapi.analyzer.visitor.MethodBodyFieldUsageVisitor;
import com.librarian.brokenapi.analyzer.visitor.context.ClassUsageContext;
import com.librarian.brokenapi.analyzer.visitor.context.FieldUsageContext;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;
import java.util.Objects;

public class UndefinedFieldHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        Integer errorLineNumber = brokenApi.getErrorLineNumber();
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] is the name of the field
        String fieldName = arguments.get(0);

        MethodBodyFieldUsageVisitor fieldUsageVisitor = new MethodBodyFieldUsageVisitor();
        brokenApi.getOldAST().accept(fieldUsageVisitor);
        List<FieldUsageContext> fieldUsageContextList = fieldUsageVisitor.getFieldUsageContextList();

        // when is an undefined field
        for (FieldUsageContext fieldUsageContext : fieldUsageContextList) {
            if (fieldUsageContext.getStartLineNumber() >= errorLineNumber
                    && fieldUsageContext.getEndLineNumber() <= errorLineNumber
                    && fieldName.equals(fieldUsageContext.getFieldName())) {
                String belongedClassName = fieldUsageContext.getBelongedClassName();
                DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
                DependencyNode dependencyNode = dependencyProperty.getDependencyNodeByClassName(belongedClassName);
                if (dependencyNode != null) {
                    ApiSignature apiSignature = new ApiSignature();
                    apiSignature.setClassName(fieldUsageContext.getClassName());
                    apiSignature.setFieldBelongedClassName(belongedClassName);
                    apiSignature.setFieldName(fieldName);
                    apiSignature.setBrokenApiType(ApiTypeEnum.FIELD);
                    brokenApi.setApiSignature(apiSignature);
                    return dependencyNode;
                }
            }
        }

        // when is an undefined inner class
        MethodBodyClassUsageVisitor methodBodyClassUsageVisitor = new MethodBodyClassUsageVisitor();
        brokenApi.getOldAST().accept(methodBodyClassUsageVisitor);
        List<ClassUsageContext> classUsageContextList = methodBodyClassUsageVisitor.getClassUsageContextList();
        for (ClassUsageContext classUsageContext : classUsageContextList) {
            if (classUsageContext.getStartLineNumber() >= errorLineNumber
                    && classUsageContext.getEndLineNumber() <= errorLineNumber
                    && isEqualClassName(classUsageContext.getClassName(), fieldName)) {
                String className = ClassUtil.removeGenericType(classUsageContext.getClassName());
                DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();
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

    private boolean isEqualClassName(String actualClassName, String exceptedClassName) {
        if (Objects.equals(exceptedClassName, actualClassName)) return true;
        exceptedClassName = ClassUtil.removeGenericType(exceptedClassName);
        actualClassName = ClassUtil.removeGenericType(actualClassName);
        if (Objects.equals(exceptedClassName, actualClassName)) return true;
        return Objects.equals(ClassUtil.getSimpleClassName(exceptedClassName), ClassUtil.getSimpleClassName(actualClassName));
    }
}

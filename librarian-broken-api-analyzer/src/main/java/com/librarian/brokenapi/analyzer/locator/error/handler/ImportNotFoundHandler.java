package com.librarian.brokenapi.analyzer.locator.error.handler;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.visitor.ImportVisitor;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.property.DependencyProperty;

import java.util.List;

public class ImportNotFoundHandler implements ErrorHandler {
    @Override
    public DependencyNode handle(BrokenApi brokenApi) {
        Integer errorLineNumber = brokenApi.getErrorLineNumber();
        List<String> arguments = brokenApi.getArguments();
        // arguments[0] can be a package prefix of a class name or a class name
        String className = ClassUtil.removeGenericType(arguments.get(0));

        DependencyProperty dependencyProperty = brokenApi.getOldTreeResolver().getDependencyProperty();

        ImportVisitor importVisitor = new ImportVisitor(errorLineNumber);
        brokenApi.getOldAST().accept(importVisitor);
        String importName = importVisitor.getImportName();

        if (importName.startsWith(className)) {
            boolean staticImport = importVisitor.isStaticImport();
            boolean onDemand = importVisitor.isOnDemand();
            if (!onDemand && staticImport) {
                importName = ClassUtil.removeLastClassName(importName);
            }

            ApiSignature apiSignature = new ApiSignature();
            apiSignature.setClassName(importName);
            apiSignature.setBrokenApiType(ApiTypeEnum.IMPORT);
            brokenApi.setApiSignature(apiSignature);
            return dependencyProperty.getDependencyNodeByClassName(importName);
        }
        return null;
    }
}

package com.librarian.hint.extraction.sourcecode.localization.visitor;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.hint.extraction.sourcecode.localization.entity.ApiLocation;
import com.librarian.hint.extraction.sourcecode.localization.entity.StaticInitializerDefinitionLocation;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.dom.ITypeBinding;
import org.eclipse.jdt.core.dom.TypeDeclaration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class StaticInitializerDefinitionVisitor extends ApiLocationVisitor {
    private final List<StaticInitializerDefinitionLocation> initializerDefinitionLocationList;

    public StaticInitializerDefinitionVisitor(CompilationUnit compilationUnit, File codeFile, ApiSignature apiSignature) {
        super(compilationUnit, codeFile, apiSignature);
        this.initializerDefinitionLocationList = new ArrayList<>();
    }

    @Override
    public boolean visit(TypeDeclaration node) {
        ITypeBinding typeBinding = node.resolveBinding();
        if (typeBinding != null) {
            String className = ClassUtil.removeGenericType(typeBinding.getQualifiedName());
            if (isEqualClassName(className, apiSignature.getClassName())) {
                StaticInitializerDefinitionLocation initializerDefinitionLocation = new StaticInitializerDefinitionLocation();
                initializerDefinitionLocation.setApiType(ApiTypeEnum.STATIC_INITIALIZER);
                initializerDefinitionLocation.setTargetApiSignature(apiSignature);
                initializerDefinitionLocation.setTypeDeclaration(node);
                initializerDefinitionLocation.setCompilationUnit(compilationUnit);
                initializerDefinitionLocation.setLocatedFile(codeFile);
                initializerDefinitionLocation.setStartLineNumber(compilationUnit.getLineNumber(node.getStartPosition()));
                initializerDefinitionLocation.setEndLineNumber(compilationUnit.getLineNumber(node.getStartPosition() + node.getLength() - 1));
                this.initializerDefinitionLocationList.add(initializerDefinitionLocation);
            }
        }
        return super.visit(node);
    }

    private boolean isEqualClassName(String exceptedClassName, String actualClassName) {
        if (Objects.equals(exceptedClassName, actualClassName)) return true;
        exceptedClassName = ClassUtil.removeGenericType(exceptedClassName);
        actualClassName = ClassUtil.removeGenericType(actualClassName);
        if (Objects.equals(exceptedClassName, actualClassName)) return true;
        return Objects.equals(ClassUtil.getSimpleClassName(exceptedClassName), ClassUtil.getSimpleClassName(actualClassName));
    }


    @Override
    public List<ApiLocation> getApiLocations() {
        return new ArrayList<>(this.initializerDefinitionLocationList);
    }
}

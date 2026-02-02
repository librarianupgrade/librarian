package com.librarian.fix.engine.check;

import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.common.util.ClassUtil;
import com.librarian.fix.engine.llm.CodeElementMapper;
import com.librarian.maven.dependency.DependencyTreeResolver;
import com.librarian.maven.dependency.property.DependencyProperty;
import org.eclipse.jdt.core.dom.*;

import java.util.*;
import java.util.stream.Collectors;

public class PatchChecker {

    private static final List<String> PASS_CLASS_NAME_LIST = List.of("java");

    private final BrokenApiUsage brokenApiUsage;

    private final CodeElementMapper codeElementMapper;

    public PatchChecker(BrokenApiUsage brokenApiUsage, CodeElementMapper codeElementMapper) {
        this.brokenApiUsage = brokenApiUsage;
        this.codeElementMapper = codeElementMapper;
    }

    public void check() {
        checkImportStatements();
    }

    private boolean checkImportClassNameConsist(List<ImportDeclaration> addedImportStatementList, List<ImportDeclaration> deletedImportStatementList) {
        Set<String> addedClassNameSet = addedImportStatementList.stream()
                .filter(decl -> !decl.isOnDemand() && !decl.isStatic())
                .map(decl -> ClassUtil.getSimpleClassName(decl.getName().getFullyQualifiedName()))
                .collect(Collectors.toSet());

        Set<String> deletedClassNameSet = deletedImportStatementList.stream()
                .filter(decl -> !decl.isOnDemand() && !decl.isStatic())
                .map(decl -> ClassUtil.getSimpleClassName(decl.getName().getFullyQualifiedName()))
                .collect(Collectors.toSet());


        for (String className : addedClassNameSet) {
            if (deletedClassNameSet.contains(className)) return true;
        }
        return false;
    }

    private void checkImportStatements() {
        DependencyTreeResolver newTreeResolver = brokenApiUsage.getBrokenApi().getNewTreeResolver();
        DependencyProperty dependencyProperty = newTreeResolver.getDependencyProperty();
        Map<String, List<String>> classNameMap = dependencyProperty.getClassNameMap();

        List<ImportDeclaration> addedImportStatementList = codeElementMapper.getAddedImportStatementList();
        List<ImportDeclaration> deletedImportStatementList = codeElementMapper.getDeletedImportStatementList();

        for (ImportDeclaration importDeclaration : addedImportStatementList) {
            if (!importDeclaration.isOnDemand() && !importDeclaration.isStatic()) {
                String importedClassName = importDeclaration.getName().getFullyQualifiedName();
                if (isPassImport(importedClassName)) {
                    continue;
                }
                String simpleClassName = ClassUtil.getSimpleClassName(importedClassName);
                if (classNameMap.containsKey(simpleClassName)) {
                    List<String> classNameList = classNameMap.get(simpleClassName);
                    if (!isValidImport(importedClassName, classNameList)) {
                        String targetClassName = classNameList.get(0);
                        AST ast = importDeclaration.getAST();
                        importDeclaration.setName(ast.newName(targetClassName));
                    }
                }
            }
        }

        // Prevent conflicts when the added import and the deleted import have the same class name,
        // which could occur namespace conflict after removing the deleted import statement.
        if (checkImportClassNameConsist(addedImportStatementList, deletedImportStatementList)) return;

        Iterator<ImportDeclaration> it = deletedImportStatementList.iterator();
        while (it.hasNext()) {
            ImportDeclaration decl = it.next();
            if (!decl.isOnDemand() && !decl.isStatic()) {
                String fqName = decl.getName().getFullyQualifiedName();
                String simpleName = ClassUtil.getSimpleClassName(fqName);
                if (classNameMap.containsKey(simpleName)) {
                    List<String> classNameList = classNameMap.get(simpleName);
                    if (isValidImport(fqName, classNameList)) {
                        it.remove();
                    }
                }
            }
        }
    }

    private boolean isPassImport(String className) {
        for (String passClassHeader : PASS_CLASS_NAME_LIST) {
            if (className.startsWith(passClassHeader)) return true;
        }
        return false;
    }

    private boolean isValidImport(String importClassName, List<String> classNameList) {
        for (String className : classNameList) {
            if (Objects.equals(importClassName, className)) {
                return true;
            }
        }
        return false;
    }
}

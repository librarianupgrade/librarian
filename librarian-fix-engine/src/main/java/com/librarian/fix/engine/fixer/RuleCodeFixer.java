package com.librarian.fix.engine.fixer;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.io.file.FileReader;
import cn.hutool.core.io.file.FileWriter;
import cn.hutool.core.util.StrUtil;
import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.brokenapi.analyzer.locator.ErrorProblemLocation;
import com.librarian.common.format.CodeFormatter;
import com.librarian.common.input.InputContext;
import com.librarian.common.util.ClassUtil;
import com.librarian.common.util.JDTUtil;
import com.librarian.common.util.SootUtil;
import com.librarian.fix.engine.FixEngine;
import com.librarian.fix.engine.FixFileProcessor;
import com.librarian.fix.engine.FixResult;
import com.librarian.fix.engine.enums.FixProcessEnum;
import com.librarian.fix.engine.llm.LLMFixModel;
import com.librarian.hint.extraction.konwledge.LibraryDatabaseManager;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jdt.core.dom.*;
import org.eclipse.jdt.core.dom.rewrite.ASTRewrite;
import org.eclipse.jdt.core.dom.rewrite.ListRewrite;
import org.eclipse.jdt.internal.compiler.problem.DefaultProblem;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.Document;
import org.eclipse.text.edits.TextEdit;
import soot.Scene;
import soot.SootClass;
import soot.SootMethod;
import soot.Type;

import java.beans.Introspector;
import java.io.File;
import java.util.*;

import static com.librarian.common.global.GlobalVariable.FIX_CODE_FILE_COUNT;
import static com.librarian.common.global.GlobalVariable.LLM_FIX_TIME;


@Slf4j
public class RuleCodeFixer extends CodeFixer {

    private static final Set<String> SPECIAL_CLASS_SET = Set.of("org.apache.maven.doxia.sink.Sink", "org.codehaus.doxia.sink.Sink");

    private static final String FIX_CODE_FILE_NAME = "fix_code_{}_{}.java.cache";

    @Override
    public FixResult fix(FixFileProcessor fixFileProcessor, LLMFixModel llmFixModel, File rootDir, File projectDir,
                         BrokenApiUsage brokenApiUsage, List<BrokenApiUsage> brokenApiUsageList,
                         InputContext inputContext, int fixDepth) {
        if (brokenApiUsage == null || brokenApiUsage.getBrokenApi() == null) {
            return FixResult.builder().fixStatus(false).fixType(FixProcessEnum.NOT_FIXED)
                    .brokenApiUsageList(brokenApiUsageList).addedBrokenApiUsageList(Collections.emptyList()).build();
        }

        File libraryDatabaseDir = inputContext.getLibraryDatabaseDir();
        File cacheDir = inputContext.getCacheDir();

        //calculate the consumed time
        long start = System.nanoTime();

        BrokenApi errorResult = brokenApiUsage.getBrokenApi();
        File codeFile = errorResult.getCodeFile();
        File processedCodeFile = fixFileProcessor.getFile(codeFile);
        File fixCodeFile;
        if (Objects.equals(errorResult.getErrorType(), "MethodMustOverrideOrImplement")) {
            fixCodeFile = removeOverrideAnnotation(brokenApiUsage, processedCodeFile, cacheDir);
        } else if (Objects.equals(errorResult.getErrorType(), "AbstractMethodMustBeImplemented")) {
            fixCodeFile = addOverriddenMethod(brokenApiUsage, processedCodeFile, libraryDatabaseDir, cacheDir);
        } else {
            throw new RuntimeException(String.format(
                    "RuleCodeFixer cannot handle error type '%s' (file: %s)",
                    errorResult.getErrorType(),
                    codeFile.getAbsolutePath()
            ));
        }
        LLM_FIX_TIME += System.nanoTime() - start;

        FixResult fixResult = checkFixResult(fixFileProcessor, rootDir,
                brokenApiUsage, brokenApiUsageList, fixCodeFile, codeFile, cacheDir);

        FixFileProcessor clonedFixFileProcessor = fixFileProcessor.clone();

        if (fixResult.isFixed()) {
            if (fixCodeFile != null) {
                clonedFixFileProcessor.addFixFile(codeFile.getAbsolutePath(), fixCodeFile);
            }
            List<BrokenApiUsage> currentBrokenApiUsageList = fixResult.getBrokenApiUsageList();
            List<BrokenApiUsage> addedBrokenApiUsageList = fixResult.getAddedBrokenApiUsageList();
            boolean fixSuccessStatus = false;

            if (CollUtil.isNotEmpty(addedBrokenApiUsageList)) {
                // if it has newly added broken API usage

                boolean allAddedBrokenApiUsageFixed = true;
                for (BrokenApiUsage addedBrokenApiUsage : addedBrokenApiUsageList) {
                    ArrayList<BrokenApiUsage> nextBrokenApiUsageList = new ArrayList<>(currentBrokenApiUsageList);
                    nextBrokenApiUsageList.addAll(addedBrokenApiUsageList);
                    FixResult nextFixResult = FixEngine.fix(clonedFixFileProcessor, llmFixModel, rootDir, projectDir, addedBrokenApiUsage, nextBrokenApiUsageList,
                            inputContext, fixDepth + 1);
                    List<BrokenApiUsage> nextAddedBrokenApiUsageList = nextFixResult.getAddedBrokenApiUsageList();
                    if (CollUtil.isNotEmpty(nextAddedBrokenApiUsageList)) {
                        allAddedBrokenApiUsageFixed = false;
                        break;
                    }
                }
                if (allAddedBrokenApiUsageFixed) {
                    log.info("All added broken api usage fixed");
                    fixFileProcessor.setTempFixFileMap(clonedFixFileProcessor.getTempFixFileMap());
                    fixSuccessStatus = true;
                }
            } else {
                // if it is having no newly added broken API usage
                fixFileProcessor.setTempFixFileMap(clonedFixFileProcessor.getTempFixFileMap());
                fixSuccessStatus = true;
            }
            if (fixSuccessStatus) {
                // fix file processor has added the fix code file
                return checkFixResult(fixFileProcessor, rootDir, brokenApiUsage, brokenApiUsageList, null, codeFile, cacheDir);
            }
        }

        return FixResult.builder().fixStatus(false).fixType(FixProcessEnum.NOT_FIXED)
                .brokenApiUsageList(brokenApiUsageList).addedBrokenApiUsageList(Collections.emptyList()).build();
    }

    private static File removeOverrideAnnotation(BrokenApiUsage brokenApiUsage, File errorCodeFile, File cacheDir) {
        String sourceCode = new FileReader(errorCodeFile).readString();
        Integer errorLineNumber = brokenApiUsage.getBrokenApi().getErrorLineNumber();

        CompilationUnit compilationUnit = JDTUtil.parseCode(errorCodeFile);
        ASTRewrite rewriter = ASTRewrite.create(compilationUnit.getAST());
        FindMethodVisitor findMethodVisitor = new FindMethodVisitor(compilationUnit, errorLineNumber);
        compilationUnit.accept(findMethodVisitor);
        MethodDeclaration targetMethodDeclaration = findMethodVisitor.getTargetMethodDeclaration();
        if (targetMethodDeclaration != null) {
            @SuppressWarnings("unchecked")
            List<IExtendedModifier> mods = targetMethodDeclaration.modifiers();
            for (Object o : mods) {
                if (o instanceof Annotation ann) {
                    if ("Override".equals(ann.getTypeName().getFullyQualifiedName())) {
                        rewriter.remove(ann, null);
                        break;
                    }
                }
            }

            Document document = new Document(sourceCode);
            TextEdit edits = rewriter.rewriteAST(document, null);
            try {
                edits.apply(document);
                String fixCode = new CodeFormatter(document.get()).startFormat();
                return saveFixProcessFile(cacheDir, FileNameUtil.getPrefix(errorCodeFile), fixCode);
            } catch (Exception e) {
                log.warn("RemoveOverrideAnnotationError: ", e);
            }
        }
        return null;
    }

    static class FindMethodVisitor extends ASTVisitor {
        @Getter
        private MethodDeclaration targetMethodDeclaration;

        private final Integer targetLine;

        public final CompilationUnit compilationUnit;

        public FindMethodVisitor(CompilationUnit compilationUnit, Integer targetLine) {
            this.compilationUnit = compilationUnit;
            this.targetLine = targetLine;
            this.targetMethodDeclaration = null;
        }

        public boolean visit(MethodDeclaration node) {
            int startLine = compilationUnit.getLineNumber(node.getStartPosition());
            int endLine = compilationUnit.getLineNumber(node.getStartPosition() + node.getLength());
            if (targetLine >= startLine && targetLine <= endLine) {
                this.targetMethodDeclaration = node;
            }
            return super.visit(node);
        }
    }

    private static File addOverriddenMethod(BrokenApiUsage brokenApiUsage, File errorCodeFile, File libraryDatabaseDir, File cacheDir) {
        DefaultProblem problem = brokenApiUsage.getBrokenApi().getProblem();
        String[] arguments = problem.getArguments();
        String methodName = arguments[0];
        String belongedClassName = arguments[2];
        List<String> paramTypeList = ClassUtil.parseParamTypeList(arguments[1]);

        String addedTargetSimpleClassName = ClassUtil.getSimpleClassName(ClassUtil.removeGenericType(arguments[3]));

        SootMethod sootMethod = getOverriddenMethod(brokenApiUsage, methodName, paramTypeList, belongedClassName, libraryDatabaseDir);
        if (sootMethod == null) {
            log.error("OverriddenMethodIsNull");
            return null;
        }

        Integer errorLineNumber = brokenApiUsage.getBrokenApi().getErrorLineNumber();
        CompilationUnit compilationUnit = JDTUtil.parseCode(errorCodeFile);
        ClassMatchVisitor classMatchVisitor = new ClassMatchVisitor(compilationUnit, errorLineNumber, addedTargetSimpleClassName);
        compilationUnit.accept(classMatchVisitor);

        ASTNode targetTypeDeclaration = classMatchVisitor.getModifiedASTNode();
        if (targetTypeDeclaration != null) {
            String fixCode = generateAddedOverriddenMethodCode(errorCodeFile, compilationUnit, targetTypeDeclaration, sootMethod, methodName, paramTypeList);
            if (fixCode != null) {
                return saveFixProcessFile(cacheDir, FileNameUtil.getPrefix(errorCodeFile), fixCode);
            }
        }

        return null;
    }

    private static org.eclipse.jdt.core.dom.Type getASTType(AST ast, String qualifiedClassName, boolean keepQualifiedClassName) {
        String cleanedQualifiedClassName = ClassUtil.removeArrayType(ClassUtil.removeGenericType(qualifiedClassName));
        String simpleClassName = ClassUtil.getSimpleClassName(cleanedQualifiedClassName);
        org.eclipse.jdt.core.dom.Type simpleType = null;

        if (ClassUtil.isPrimitiveType(simpleClassName)) {
            simpleType = switch (simpleClassName) {
                case "int" -> ast.newPrimitiveType(PrimitiveType.INT);
                case "byte" -> ast.newPrimitiveType(PrimitiveType.BYTE);
                case "short" -> ast.newPrimitiveType(PrimitiveType.SHORT);
                case "long" -> ast.newPrimitiveType(PrimitiveType.LONG);
                case "float" -> ast.newPrimitiveType(PrimitiveType.FLOAT);
                case "double" -> ast.newPrimitiveType(PrimitiveType.DOUBLE);
                case "char" -> ast.newPrimitiveType(PrimitiveType.CHAR);
                case "boolean" -> ast.newPrimitiveType(PrimitiveType.BOOLEAN);
                case "void" -> ast.newPrimitiveType(PrimitiveType.VOID);
                default -> ast.newPrimitiveType(PrimitiveType.INT);
            };
        } else {
            if (keepQualifiedClassName) {
                simpleType = ast.newSimpleType(ast.newName(cleanedQualifiedClassName));
            } else {
                simpleType = ast.newSimpleType(ast.newSimpleName(simpleClassName));
            }
        }

        int arrayDimension = ClassUtil.getArrayDimension(qualifiedClassName);

        for (int i = 0; i < arrayDimension; i++) {
            simpleType = ast.newArrayType(simpleType);
        }
        return simpleType;
    }

    private static Modifier getMethodModifier(AST ast, SootMethod sootMethod) {
        if (sootMethod.isPublic()) {
            return ast.newModifier(Modifier.ModifierKeyword.PUBLIC_KEYWORD);
        } else if (sootMethod.isPrivate()) {
            return ast.newModifier(Modifier.ModifierKeyword.PRIVATE_KEYWORD);
        } else if (sootMethod.isProtected()) {
            return ast.newModifier(Modifier.ModifierKeyword.PROTECTED_KEYWORD);
        }
        return ast.newModifier(Modifier.ModifierKeyword.PUBLIC_KEYWORD);
    }

    private static String getMethodArgName(String className, int index) {
        if (ClassUtil.isPrimitiveType(className)) {
            return className.substring(0, 1).toLowerCase() + index;
        } else {
            return Introspector.decapitalize(className) + index;
        }
    }

    static class ClassMatchVisitor extends ASTVisitor {
        private final String simpleClassName;

        private final CompilationUnit compilationUnit;

        private final Integer targetLineNumber;

        @Getter
        @Setter
        private ASTNode modifiedASTNode;

        public ClassMatchVisitor(CompilationUnit compilationUnit, Integer targetLineNumber, String simpleClassName) {
            this.compilationUnit = compilationUnit;
            this.targetLineNumber = targetLineNumber;
            this.simpleClassName = simpleClassName;
        }

        @Override
        public boolean visit(ClassInstanceCreation node) {
            AnonymousClassDeclaration anon = node.getAnonymousClassDeclaration();
            if (anon != null
                    && isEqualClassName(node.getType().toString(), simpleClassName) && containsTargetLine(node)) {
                this.modifiedASTNode = anon;
            }
            return super.visit(node);
        }

        @Override
        public boolean visit(TypeDeclaration node) {
            String identifier = node.getName().getIdentifier();
            if (isEqualClassName(identifier, simpleClassName) && containsTargetLine(node)) {
                this.modifiedASTNode = node;
            }
            return super.visit(node);
        }

        private boolean containsTargetLine(ASTNode node) {
            int startLine = compilationUnit.getLineNumber(node.getStartPosition());
            int endLine = compilationUnit.getLineNumber(node.getStartPosition() + node.getLength() - 1);
            return startLine <= this.targetLineNumber && this.targetLineNumber <= endLine;
        }

        private boolean isEqualClassName(String exceptedClassName, String actualClassName) {
            if (Objects.equals(exceptedClassName, actualClassName)) return true;
            exceptedClassName = ClassUtil.removeGenericType(exceptedClassName);
            actualClassName = ClassUtil.removeGenericType(actualClassName);
            if (Objects.equals(exceptedClassName, actualClassName)) return true;
            return Objects.equals(ClassUtil.getSimpleClassName(exceptedClassName), ClassUtil.getSimpleClassName(actualClassName));
        }
    }

    private static boolean containImportStatement(final ImportDeclaration targetImportDeclaration,
                                                  final List<ImportDeclaration> importDeclarationList) {
        for (ImportDeclaration importDeclaration : importDeclarationList) {
            boolean isMatched = targetImportDeclaration.subtreeMatch(new ASTMatcher(false), importDeclaration);
            if (isMatched) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsEqualImportClassName(String typeName, List<ImportDeclaration> importDeclarationList) {
        for (ImportDeclaration importDeclaration : importDeclarationList) {
            if (!importDeclaration.isOnDemand() && !importDeclaration.isStatic()) {
                String qualifiedImportName = importDeclaration.getName().getFullyQualifiedName();
                String actualSimpleName = ClassUtil.getSimpleClassName(ClassUtil.removeGenericType(qualifiedImportName));
                String exceptedSimpleName = ClassUtil.getSimpleClassName(ClassUtil.removeGenericType(typeName));
                if (Objects.equals(actualSimpleName, exceptedSimpleName)) return true;
            }
        }
        return false;
    }

    private static boolean containsAbstractedMethod(ASTNode typeDeclaration, String methodName, List<String> paramTypeList) {
        for (String typeName : paramTypeList) {
            if (SPECIAL_CLASS_SET.contains(typeName)) return false;
        }

        List<MethodDeclaration> methodDeclarationList = new ArrayList<>();
        typeDeclaration.accept(new ASTVisitor() {
            @Override
            public boolean visit(MethodDeclaration node) {
                methodDeclarationList.add(node);
                return super.visit(node);
            }
        });

        for (MethodDeclaration methodDeclaration : methodDeclarationList) {
            if (isEqualMethod(methodDeclaration, methodName, paramTypeList)) return true;
        }
        return false;
    }

    private static boolean isEqualMethod(MethodDeclaration methodDeclaration, String methodName, List<String> paramTypeList) {
        String name = methodDeclaration.getName().getIdentifier();
        if (!Objects.equals(name, methodName)) return false;
        List<SingleVariableDeclaration> actualParamList = methodDeclaration.parameters();

        if (actualParamList.size() != paramTypeList.size()) return false;
        for (int i = 0; i < actualParamList.size(); i++) {
            String exceptedClassName = ClassUtil.getSimpleClassName(ClassUtil.removeGenericType(paramTypeList.get(i)));
            String actualClassName = ClassUtil.getSimpleClassName(ClassUtil.removeGenericType(getClassName(actualParamList.get(i).getType())));
            if (!Objects.equals(exceptedClassName, actualClassName)) return false;
        }
        return true;
    }

    private static String getClassName(org.eclipse.jdt.core.dom.Type type) {
        if (type == null) return null;
        if (type instanceof SimpleType) {
            return ((SimpleType) type).getName().getFullyQualifiedName();
        } else if (type instanceof ParameterizedType) {
            return ((ParameterizedType) type).getType().toString();
        } else if (type instanceof ArrayType) {
            return ((ArrayType) type).getElementType().toString() + "[]";
        } else if (type instanceof WildcardType) {
            return "";
        }
        return type.toString();
    }

    private static String generateAddedOverriddenMethodCode(File codeFile, CompilationUnit compilationUnit, ASTNode typeDeclaration, SootMethod sootMethod,
                                                            String methodName, List<String> paramTypeList) {

        if (containsAbstractedMethod(typeDeclaration, methodName, paramTypeList)) {
            // if it has contains the abstracted method, direct return the original code
            String sourceCode = new FileReader(codeFile).readString();
            return new CodeFormatter(sourceCode).startFormat();
        }

        AST ast = compilationUnit.getAST();
        ASTRewrite rewrite = ASTRewrite.create(ast);
        MethodDeclaration newMethod = ast.newMethodDeclaration();
        ListRewrite importsRewrite = rewrite.getListRewrite(
                compilationUnit,
                CompilationUnit.IMPORTS_PROPERTY
        );
        List<ImportDeclaration> existedImportDeclarationList = JDTUtil.getImportDeclarations(codeFile);

        // set method name
        newMethod.setName(ast.newSimpleName(methodName));

        // set return type
        String returnTypeName = sootMethod.getReturnType().toQuotedString();
        String returnClassName = ClassUtil.removeArrayType(ClassUtil.removeGenericType(returnTypeName));
        newMethod.setReturnType2(getASTType(ast, returnTypeName, false));
        if (!ClassUtil.isPrimitiveType(returnClassName)) {
            ImportDeclaration returnTypeImportStatement = ast.newImportDeclaration();
            returnTypeImportStatement.setName(ast.newName(returnClassName));
            // insert the import statement when this import statement is not existed
            if (!containImportStatement(returnTypeImportStatement, existedImportDeclarationList)) {
                importsRewrite.insertLast(returnTypeImportStatement, null);
            }
        }

        // add @Override annotation
        MarkerAnnotation overrideAnno = ast.newMarkerAnnotation();
        overrideAnno.setTypeName(ast.newSimpleName("Override"));
        newMethod.modifiers().add(0, overrideAnno);

        // add parameter
        int index = 0;
        for (String paramType : paramTypeList) {
            boolean hasEqualImportClassName = containsEqualImportClassName(paramType, existedImportDeclarationList);

            String paramTypeName = ClassUtil.removeArrayType(ClassUtil.removeGenericType(paramType));
            String simpleParamTypeName = ClassUtil.getSimpleClassName(paramTypeName);
            SingleVariableDeclaration param = ast.newSingleVariableDeclaration();
            param.setType(getASTType(ast, paramType, hasEqualImportClassName));
            param.setName(ast.newSimpleName(getMethodArgName(simpleParamTypeName, index)));
            newMethod.parameters().add(param);

            if (!ClassUtil.isPrimitiveType(paramTypeName)) {
                ImportDeclaration paramImportStatement = ast.newImportDeclaration();
                paramImportStatement.setName(ast.newName(paramTypeName));
                // insert the import statement when this import statement is not existed
                if (!containImportStatement(paramImportStatement, existedImportDeclarationList) && !hasEqualImportClassName) {
                    importsRewrite.insertLast(paramImportStatement, null);
                }
            }
            index += 1;
        }

        // add parameter
        newMethod.modifiers().add(getMethodModifier(ast, sootMethod));

        // set method body
        Block body = ast.newBlock();
        ThrowStatement throwStmt = ast.newThrowStatement();
        ClassInstanceCreation exc = ast.newClassInstanceCreation();
        exc.setType(ast.newSimpleType(ast.newSimpleName("UnsupportedOperationException")));
        throwStmt.setExpression(exc);
        body.statements().add(throwStmt);
        newMethod.setBody(body);

        ChildListPropertyDescriptor bodyDesc = null;
        for (Object raw : typeDeclaration.structuralPropertiesForType()) {
            StructuralPropertyDescriptor desc = (StructuralPropertyDescriptor) raw;
            if (desc instanceof ChildListPropertyDescriptor
                    && "bodyDeclarations".equals(desc.getId())) {
                bodyDesc = (ChildListPropertyDescriptor) desc;
                break;
            }
        }

        if (bodyDesc == null) return null;

        ListRewrite listRewrite = rewrite.getListRewrite(
                typeDeclaration,
                bodyDesc
        );
        listRewrite.insertLast(newMethod, null);

        // transform to code
        String sourceCode = new FileReader(codeFile).readString();
        Document document = new Document(sourceCode);
        try {
            TextEdit astEdits = rewrite.rewriteAST(document, null);
            astEdits.apply(document);
            return new CodeFormatter(document.get()).startFormat();
        } catch (BadLocationException e) {
            return null;
        }
    }

    private static SootMethod getOverriddenMethod(BrokenApiUsage brokenApiUsage, String methodName,
                                                  List<String> paramTypeList, String belongedClassName, File libraryDatabaseDir) {
        ErrorProblemLocation errorProblemLocation = brokenApiUsage.getBrokenApi().getErrorProblemLocation();
        String groupId = errorProblemLocation.getGroupId();
        String artifactId = errorProblemLocation.getArtifactId();
        String newVersion = errorProblemLocation.getNewVersion();
        LibraryDatabaseManager libraryDatabaseManager = new LibraryDatabaseManager(libraryDatabaseDir);
        File libraryJarFile = libraryDatabaseManager.getLibraryJarFile(groupId, artifactId, newVersion);
        SootUtil.initializeSoot(List.of(libraryJarFile));

        SootClass sootClass = Scene.v().getSootClass(ClassUtil.removeGenericType(belongedClassName));

        List<SootMethod> sootMethodList = sootClass.getMethods();
        if (CollUtil.isNotEmpty(sootMethodList)) {
            for (SootMethod sootMethod : sootMethodList) {
                if (isEqualMethod(sootMethod, methodName, paramTypeList)) {
                    return sootMethod;
                }
            }
        }
        return null;
    }

    private static boolean isEqualMethod(SootMethod sootMethod, String targetMethodName, List<String> targetParameters) {
        if (!Objects.equals(targetMethodName, sootMethod.getName())) {
            return false;
        }
        if (targetParameters.size() != sootMethod.getParameterCount()) return false;

        List<Type> parameterTypes = sootMethod.getParameterTypes();

        for (int i = 0; i < targetParameters.size(); i++) {
            String targetSimpleParamClassName = ClassUtil.getSimpleClassName(ClassUtil.removeGenericType(targetParameters.get(i)));
            String actualClassName = parameterTypes.get(i).toQuotedString().replaceAll("\\$", ".");
            String actualSimpleClassName = ClassUtil.getSimpleClassName(ClassUtil.removeGenericType(actualClassName));
            if (!Objects.equals(targetSimpleParamClassName, actualSimpleClassName)) return false;
        }
        return true;
    }

    private static File saveFixProcessFile(File cacheDir, String tempFilePrefix, String fixCode) {
        FIX_CODE_FILE_COUNT += 1;
        File rootDir = FileUtil.file(cacheDir, "fix_process_files");
        tempFilePrefix = tempFilePrefix.replaceAll("(?:fix|code|_|\\.java\\.cache|\\d)+", "");
        File fixCodeFile = FileUtil.file(rootDir, StrUtil.format(FIX_CODE_FILE_NAME, tempFilePrefix, FIX_CODE_FILE_COUNT));
        return new FileWriter(fixCodeFile).write(fixCode);
    }
}

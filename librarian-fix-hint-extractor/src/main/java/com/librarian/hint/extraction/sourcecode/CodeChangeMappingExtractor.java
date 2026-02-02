package com.librarian.hint.extraction.sourcecode;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileReader;
import cn.hutool.core.io.file.FileWriter;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.CodeUtil;
import com.librarian.common.util.JDTUtil;
import com.librarian.hint.extraction.similiarity.CodeSimilarityResult;
import com.librarian.hint.extraction.slicing.CodeSlicer;
import com.librarian.hint.extraction.slicing.SlicingFactory;
import com.librarian.hint.extraction.slicing.SlicingResult;
import com.librarian.hint.extraction.sourcecode.localization.entity.ApiLocation;
import com.librarian.hint.extraction.sourcecode.visitor.BodyDeclarationVisitor;
import com.librarian.hint.extraction.sourcecode.visitor.DeclarationStartLineVisitor;
import com.librarian.hint.extraction.sourcecode.visitor.InitializerAndFieldLineVisitor;
import com.librarian.hint.extraction.sourcecode.visitor.TargetDeclaration;
import com.librarian.mapping.LineMappingResult;
import com.librarian.mapping.StatementLineMapper;
import org.eclipse.jdt.core.dom.AbstractTypeDeclaration;
import org.eclipse.jdt.core.dom.BodyDeclaration;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public class CodeChangeMappingExtractor {

    private static final Logger log = LoggerFactory.getLogger(CodeChangeMappingExtractor.class);

    public static CodeChangeMapping extract(SourceCodeExtractionResult codeExtractionResult, CodeSimilarityResult codeSimilarityResult,
                                            Integer criterionLineNumber, ApiLocation newApiLocation, List<File> jarFileList, boolean enableSlicing) {
        ApiLocation oldApiLocation = codeExtractionResult.getApiLocation();
        SlicingResult slicingResult = codeExtractionResult.getSlicingResult();

        TargetDeclaration oldTargetDeclaration = null;
        TargetDeclaration newTargetDeclaration = null;

        try {
            // Extract the single BodyDeclaration from the full source.
            // Enables more precise statement-level mapping within the method.
            oldTargetDeclaration = getTargetDeclaration(oldApiLocation.getLocatedFile(), criterionLineNumber);
            newTargetDeclaration = getTargetDeclaration(newApiLocation.getLocatedFile(), newApiLocation.getStartLineNumber());

            if (oldTargetDeclaration != null && newTargetDeclaration != null) {
                // indicates the fix hint is inside the method declaration
                return extractFromMethodInside(slicingResult, codeSimilarityResult, oldTargetDeclaration, newTargetDeclaration,
                        criterionLineNumber, newApiLocation, jarFileList, enableSlicing);
            } else if (newApiLocation.getApiType() == ApiTypeEnum.STATIC_INITIALIZER) {
                // indicate the fix hint is inside the static initializer
                return extractFromStaticInitializer(slicingResult, codeSimilarityResult, newApiLocation, jarFileList);
            } else {
                // indicates the fix hint is outside the method declaration
                return extractFromMethodOutside(slicingResult, codeSimilarityResult, newApiLocation, jarFileList);
            }
        } catch (IOException e) {
            log.warn("CodeChangeExtractionError: ", e);
        } finally {
            if (oldTargetDeclaration != null) {
                FileUtil.del(oldTargetDeclaration.getTargetFile());
            }
            if (newTargetDeclaration != null) {
                FileUtil.del(newTargetDeclaration.getTargetFile());
            }
        }
        return null;
    }

    private static CodeChangeMapping extractFromStaticInitializer(SlicingResult slicingResult, CodeSimilarityResult codeSimilarityResult,
                                                                  ApiLocation newApiLocation, List<File> jarFileList) {
        CodeSlicer.initSlicingEnvironment(jarFileList);
        // directly add all field and static initializer as the refactored code
        File locatedFile = newApiLocation.getLocatedFile();
        CompilationUnit compilationUnit = JDTUtil.parseCode(locatedFile);
        InitializerAndFieldLineVisitor initializerAndFieldLineVisitor = new InitializerAndFieldLineVisitor(compilationUnit);
        compilationUnit.accept(initializerAndFieldLineVisitor);
        List<Integer> targetLineNuberList = initializerAndFieldLineVisitor.getTargetLineNuberList();

        CodeSlicer codeSlicer = SlicingFactory.getCodeSlicer(newApiLocation.getLocatedFile(), targetLineNuberList, jarFileList,
                newApiLocation.getLocatedApiSignature());
        if (codeSlicer == null) return null;
        SlicingResult newSlicingResult = codeSlicer.slicedCodeWithSyntaxCompletion();

        CodeChangeMapping codeChangeMapping = new CodeChangeMapping();
        codeChangeMapping.setPreviousCode(slicingResult.getSlicedCode());
        codeChangeMapping.setSimilarityScore(codeSimilarityResult.getSimilarityScore());
        codeChangeMapping.setRefactoredCode(newSlicingResult.getSlicedCode());
        return codeChangeMapping;

    }

    private static CodeChangeMapping extractFromMethodOutside(SlicingResult slicingResult, CodeSimilarityResult codeSimilarityResult,
                                                              ApiLocation newApiLocation, List<File> jarFileList) {
        CodeSlicer.initSlicingEnvironment(jarFileList);
        CodeSlicer codeSlicer = SlicingFactory.getCodeSlicer(newApiLocation.getLocatedFile(), List.of(newApiLocation.getStartLineNumber()), jarFileList,
                newApiLocation.getLocatedApiSignature());
        if (codeSlicer == null) return null;
        SlicingResult newSlicingResult = codeSlicer.slicedCodeWithSyntaxCompletion();

        CodeChangeMapping codeChangeMapping = new CodeChangeMapping();
        codeChangeMapping.setPreviousCode(slicingResult.getSlicedCode());
        codeChangeMapping.setSimilarityScore(codeSimilarityResult.getSimilarityScore());
        codeChangeMapping.setRefactoredCode(newSlicingResult.getSlicedCode());
        return codeChangeMapping;
    }

    private static CodeChangeMapping extractFromMethodInside(SlicingResult slicingResult, CodeSimilarityResult codeSimilarityResult,
                                                             TargetDeclaration oldTargetDeclaration, TargetDeclaration newTargetDeclaration,
                                                             Integer criterionLineNumber, ApiLocation newApiLocation, List<File> jarFileList,
                                                             boolean enableSlicing) throws IOException {
        CodeChangeMapping codeChangeMapping = new CodeChangeMapping();
        codeChangeMapping.setPreviousCode(slicingResult.getSlicedCode());
        codeChangeMapping.setSimilarityScore(codeSimilarityResult.getSimilarityScore());

        // get the line number mapped to the shadow API in the upgraded library version
        Integer mappedLineNumber = mapStatement(oldTargetDeclaration, newTargetDeclaration, criterionLineNumber);
        if (mappedLineNumber == -1 || !enableSlicing) {
            // the default solution
            String sourceCode = oldTargetDeclaration.getBodyDeclaration().toString();
            codeChangeMapping.setPreviousCode(CodeUtil.removeJavaDoc(sourceCode));

            sourceCode = newTargetDeclaration.getBodyDeclaration().toString();
            codeChangeMapping.setRefactoredCode(CodeUtil.removeJavaDoc(sourceCode));
        } else {
            // start slicing via the shadow API in the upgraded library version
            CodeSlicer.initSlicingEnvironment(jarFileList);
            CodeSlicer codeSlicer = SlicingFactory.getCodeSlicer(newApiLocation.getLocatedFile(), List.of(mappedLineNumber), jarFileList,
                    newApiLocation.getLocatedApiSignature());
            if (codeSlicer == null) return null;

            SlicingResult newSlicingResult = codeSlicer.slicedCodeWithSyntaxCompletion();
            codeChangeMapping.setRefactoredCode(newSlicingResult.getSlicedCode());
        }
        return codeChangeMapping;
    }


    private static Integer mapStatement(TargetDeclaration oldTargetDeclaration, TargetDeclaration newTargetDeclaration,
                                        Integer criterionLineNumber) throws IOException {
        File oldTargetFile = oldTargetDeclaration.getTargetFile();
        File newTargetFile = newTargetDeclaration.getTargetFile();
        LineMappingResult lineMappingResult = StatementLineMapper.compute(oldTargetFile, newTargetFile);

        Map<Integer, Integer> lineMap = lineMappingResult.getLineMap();

        // calculate the line number
        CompilationUnit oldAST = JDTUtil.parseCode(oldTargetFile);
        DeclarationStartLineVisitor oldStartLineVisitor = new DeclarationStartLineVisitor(oldAST);
        oldAST.accept(oldStartLineVisitor);
        Integer oldStartLine = oldStartLineVisitor.getStartLine();

        CompilationUnit newAST = JDTUtil.parseCode(newTargetFile);
        DeclarationStartLineVisitor newStartLineVisitor = new DeclarationStartLineVisitor(newAST);
        newAST.accept(newStartLineVisitor);
        Integer newStartLine = newStartLineVisitor.getStartLine();

        Integer startLineNumber = oldTargetDeclaration.getStartLineNumber();
        Integer deltaLineNumber = criterionLineNumber - startLineNumber + oldStartLine;

        Integer mappedDeltaLineNumber = lineMap.getOrDefault(deltaLineNumber, -1);

        if (mappedDeltaLineNumber == -1) return -1;

        return newTargetDeclaration.getStartLineNumber() + mappedDeltaLineNumber - newStartLine;
    }

    private static TargetDeclaration getTargetDeclaration(File codeFile, Integer lineNumber) {
        CompilationUnit compilationUnit = JDTUtil.parseCode(codeFile);
        BodyDeclarationVisitor oldBodyVisitor = new BodyDeclarationVisitor(compilationUnit, lineNumber);
        compilationUnit.accept(oldBodyVisitor);
        BodyDeclaration bodyDeclaration = oldBodyVisitor.getBodyDeclaration();
        AbstractTypeDeclaration parentTypeDeclaration = JDTUtil.getParentTypeDeclaration(bodyDeclaration);
        if (bodyDeclaration == null) return null;

        String completeCode = new FileReader(codeFile).readString();
        int startPosition = bodyDeclaration.getStartPosition();
        int endPosition = bodyDeclaration.getStartPosition() + bodyDeclaration.getLength();
        String bodySource = completeCode.substring(startPosition, endPosition);
        String className = parentTypeDeclaration != null ? parentTypeDeclaration.getName().getFullyQualifiedName() : "Dummy";

        // Wrap the snippet as a complete Java class
        bodySource = "public class " + className + " {\n" + bodySource + "\n}";
        File targetCodeFile = FileUtil.createTempFile("TargetCode_", ".java", FileUtil.getTmpDir(), true);
        new FileWriter(targetCodeFile).write(bodySource);

        return new TargetDeclaration(bodyDeclaration, compilationUnit, targetCodeFile);
    }
}

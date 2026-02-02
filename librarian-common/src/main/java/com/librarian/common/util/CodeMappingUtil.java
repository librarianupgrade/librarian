package com.librarian.common.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Pair;
import lombok.Getter;
import org.eclipse.jdt.core.dom.*;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CodeMappingUtil {

    static class DeclarationInTargetLineVisitor extends ASTVisitor {
        private final Integer targetLine;

        private final CompilationUnit compilationUnit;

        @Getter
        private MethodDeclaration methodDeclaration = null;

        @Getter
        private AbstractTypeDeclaration typeDeclaration = null;

        public DeclarationInTargetLineVisitor(Integer targetLine, CompilationUnit compilationUnit) {
            this.targetLine = targetLine;
            this.compilationUnit = compilationUnit;
        }

        public void setMethodDeclaration(MethodDeclaration methodDeclaration) {
            this.methodDeclaration = methodDeclaration;
        }

        public void setTypeDeclaration(AbstractTypeDeclaration typeDeclaration) {
            this.typeDeclaration = typeDeclaration;
        }

        @Override
        public boolean visit(MethodDeclaration node) {
            if (containsTargetLine(node)) {
                setMethodDeclaration(node);
            }
            return super.visit(node);
        }

        @Override
        public boolean visit(TypeDeclaration node) {
            if (containsTargetLine(node)) {
                setTypeDeclaration(node);
            }
            return super.visit(node);
        }

        @Override
        public boolean visit(EnumDeclaration node) {
            if (containsTargetLine(node)) {
                setTypeDeclaration(node);
            }
            return super.visit(node);
        }

        @Override
        public boolean visit(RecordDeclaration node) {
            if (containsTargetLine(node)) {
                setTypeDeclaration(node);
            }
            return super.visit(node);
        }

        private boolean containsTargetLine(ASTNode node) {
            int startLineNumber = compilationUnit.getLineNumber(node.getStartPosition());
            int endLineNumber = compilationUnit.getLineNumber(node.getStartPosition() + node.getLength() - 1);
            return startLineNumber <= targetLine && targetLine <= endLineNumber;
        }
    }

    static class MethodMatchVisitor extends ASTVisitor {
        private final MethodDeclaration targetMethodDeclaration;

        private MethodDeclaration matchedMethodDeclaration;

        public MethodMatchVisitor(MethodDeclaration targetMethodDeclaration) {
            this.targetMethodDeclaration = targetMethodDeclaration;
            this.matchedMethodDeclaration = null;
        }

        public void setMatchedMethodDeclaration(MethodDeclaration matchedMethodDeclaration) {
            this.matchedMethodDeclaration = matchedMethodDeclaration;
        }

        public MethodDeclaration getMatchedMethodDeclaration() {
            return matchedMethodDeclaration;
        }

        @Override
        public boolean visit(MethodDeclaration node) {
            if (isMatchedMethodDeclaration(targetMethodDeclaration, node)) {
                setMatchedMethodDeclaration(node);
            }
            return super.visit(node);
        }

        private boolean isMatchedMethodDeclaration(MethodDeclaration m1, MethodDeclaration m2) {
            @SuppressWarnings("unchecked")
            List<SingleVariableDeclaration> p1 = m1.parameters();
            @SuppressWarnings("unchecked")
            List<SingleVariableDeclaration> p2 = m2.parameters();

            if (Objects.equals(m1.getName().getIdentifier(), m2.getName().getIdentifier())
                    && p1.size() == p2.size()) {
                for (int i = 0; i < p1.size(); i++) {
                    SingleVariableDeclaration sv1 = p1.get(i);
                    SingleVariableDeclaration sv2 = p2.get(i);

                    if (!Objects.equals(sv1.getType().toString(), sv2.getType().toString())) {
                        return false;
                    }
                }
            } else {
                return false;
            }

            AbstractTypeDeclaration t1 = getParentTypeDeclaration(m1);
            AbstractTypeDeclaration t2 = getParentTypeDeclaration(m2);
            if (t1 != null && t2 != null) {
                return Objects.equals(t1.getName().getIdentifier(), t2.getName().getIdentifier());
            } else {
                return false;
            }
        }

        private AbstractTypeDeclaration getParentTypeDeclaration(MethodDeclaration m) {
            ASTNode node = m;
            while (node != null) {
                if (node instanceof AbstractTypeDeclaration) {
                    return (AbstractTypeDeclaration) node;
                } else {
                    node = node.getParent();
                }
            }
            return null;
        }
    }

    static class TypeDeclarationMatchVisitor extends ASTVisitor {
        private final AbstractTypeDeclaration targetTypeDeclaration;

        private AbstractTypeDeclaration matchedTypeDeclaration;

        public TypeDeclarationMatchVisitor(AbstractTypeDeclaration targetTypeDeclaration) {
            this.targetTypeDeclaration = targetTypeDeclaration;
            this.matchedTypeDeclaration = null;
        }

        public void setMatchedTypeDeclaration(AbstractTypeDeclaration matchedTypeDeclaration) {
            this.matchedTypeDeclaration = matchedTypeDeclaration;
        }

        public AbstractTypeDeclaration getMatchedTypeDeclaration() {
            return matchedTypeDeclaration;
        }

        @Override
        public boolean visit(TypeDeclaration node) {
            if (isMatchedTypeDeclaration(node, targetTypeDeclaration)) {
                setMatchedTypeDeclaration(node);
            }
            return super.visit(node);
        }

        @Override
        public boolean visit(EnumDeclaration node) {
            if (isMatchedTypeDeclaration(node, targetTypeDeclaration)) {
                setMatchedTypeDeclaration(node);
            }
            return super.visit(node);
        }

        @Override
        public boolean visit(RecordDeclaration node) {
            if (isMatchedTypeDeclaration(node, targetTypeDeclaration)) {
                setMatchedTypeDeclaration(node);
            }
            return super.visit(node);
        }

        private boolean isMatchedTypeDeclaration(AbstractTypeDeclaration t1, AbstractTypeDeclaration t2) {
            if (!Objects.equals(t1.getClass(), t2.getClass())) return false;

            String identifier1 = t1.getName().getIdentifier();
            String identifier2 = t2.getName().getIdentifier();

            return Objects.equals(identifier1, identifier2);
        }
    }

    public static Integer mappingCodeWithLineNumber(File currentFile, File targetFile, Integer lineNumber) {
        try {
            String[] currentLines = Files.readAllLines(currentFile.toPath()).toArray(new String[0]);
            String[] newFileLines = Files.readAllLines(targetFile.toPath()).toArray(new String[0]);

            if (lineNumber < 1 || lineNumber > currentLines.length) {
                return lineNumber;
            }

            // Obtain the approximate range where the target lines reside, rather than mapping the entire file. 
            // If the line number falls within a method, then you only need to map all the line numbers inside that method
            List<Pair<String, Integer>> targetLineList = new ArrayList<>();

            CompilationUnit oldFileUnit = JDTUtil.parseCode(currentFile);
            DeclarationInTargetLineVisitor declarationInTargetLineVisitor = new DeclarationInTargetLineVisitor(lineNumber, oldFileUnit);
            oldFileUnit.accept(declarationInTargetLineVisitor);
            MethodDeclaration methodDeclaration = declarationInTargetLineVisitor.getMethodDeclaration();
            AbstractTypeDeclaration typeDeclaration = declarationInTargetLineVisitor.getTypeDeclaration();
            if (methodDeclaration != null) {
                // Here, we need to find the parent method declaration of the found method declaration
                // to prevent cases where a method is defined within the method.
                MethodDeclaration parentMethodDeclaration = getCloestParentMethodDeclaration(methodDeclaration);
                if (parentMethodDeclaration != null) {
                    methodDeclaration = parentMethodDeclaration;
                }

                // find the method declaration in the target code file
                CompilationUnit newFileUnit = JDTUtil.parseCode(targetFile);
                MethodMatchVisitor methodMatchVisitor = new MethodMatchVisitor(methodDeclaration);
                newFileUnit.accept(methodMatchVisitor);
                MethodDeclaration matchedMethodDeclaration = methodMatchVisitor.getMatchedMethodDeclaration();
                if (matchedMethodDeclaration != null) {
                    int startLineNumber = newFileUnit.getLineNumber(matchedMethodDeclaration.getStartPosition());
                    int endLineNumber = newFileUnit.getLineNumber(matchedMethodDeclaration.getStartPosition() + matchedMethodDeclaration.getLength() - 1);

                    for (int i = startLineNumber; i <= endLineNumber; i++) {
                        targetLineList.add(new Pair<>(newFileLines[i - 1], i));
                    }
                }
            } else if (typeDeclaration != null) {
                // find the type declaration in the target code file
                CompilationUnit newFileUnit = JDTUtil.parseCode(targetFile);
                TypeDeclarationMatchVisitor typeDeclarationMatchVisitor = new TypeDeclarationMatchVisitor(typeDeclaration);
                newFileUnit.accept(typeDeclarationMatchVisitor);
                AbstractTypeDeclaration matchedTypeDeclaration = typeDeclarationMatchVisitor.getMatchedTypeDeclaration();
                if (matchedTypeDeclaration != null) {
                    int startLineNumber = newFileUnit.getLineNumber(matchedTypeDeclaration.getStartPosition());
                    int endLineNumber = newFileUnit.getLineNumber(matchedTypeDeclaration.getStartPosition() + matchedTypeDeclaration.getLength() - 1);

                    for (int i = startLineNumber; i <= endLineNumber; i++) {
                        targetLineList.add(new Pair<>(newFileLines[i - 1], i));
                    }
                }
            }

            if (CollUtil.isEmpty(targetLineList)) {
                for (int i = 0; i < newFileLines.length; i++) {
                    targetLineList.add(new Pair<>(newFileLines[i], i + 1));
                }
            }

            String referenceLine = currentLines[lineNumber - 1];
            int bestLine = -1;
            double bestScore = -1.0;

            for (Pair<String, Integer> pair : targetLineList) {
                String statement = pair.getKey();
                Integer line = pair.getValue();
                double score = StringSimilarityUtil.levenshteinSimilarity(referenceLine, statement);
                if (score > bestScore) {
                    bestScore = score;
                    bestLine = line;
                }
            }
            if (bestLine == -1) bestLine = lineNumber;
            return bestLine;
        } catch (Exception e) {
            return lineNumber;
        }
    }

    private static MethodDeclaration getCloestParentMethodDeclaration(MethodDeclaration node) {
        ASTNode parentMethodDeclaration = node;
        while (parentMethodDeclaration != null) {
            parentMethodDeclaration = parentMethodDeclaration.getParent();
            if (parentMethodDeclaration instanceof MethodDeclaration methodDeclaration) {
                return methodDeclaration;
            }
        }
        return null;
    }
}

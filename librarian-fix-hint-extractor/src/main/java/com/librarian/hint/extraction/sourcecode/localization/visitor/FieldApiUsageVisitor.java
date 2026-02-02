package com.librarian.hint.extraction.sourcecode.localization.visitor;

import com.librarian.brokenapi.analyzer.ApiSignature;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.ClassUtil;
import com.librarian.hint.extraction.sourcecode.localization.entity.ApiLocation;
import com.librarian.hint.extraction.sourcecode.localization.entity.FieldApiUsageLocation;
import org.eclipse.jdt.core.dom.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class FieldApiUsageVisitor extends ApiLocationVisitor {

    private final List<FieldApiUsageLocation> fieldApiUsageLocationList;

    public FieldApiUsageVisitor(CompilationUnit compilationUnit, File codeFile, ApiSignature apiSignature) {
        super(compilationUnit, codeFile, apiSignature);
        this.fieldApiUsageLocationList = new ArrayList<>();
    }

    @Override
    public boolean visit(FieldAccess node) {
        IVariableBinding bind = node.resolveFieldBinding();
        if (bind != null) {
            ITypeBinding typeBinding = bind.getType();
            if (typeBinding != null) {
                String fieldName = bind.getName();
                String fieldClassName = ClassUtil.removeGenericType(typeBinding.getQualifiedName());
                if (isEqualField(fieldName, apiSignature.getFieldName())) {
                    FieldApiUsageLocation fieldApiUsageLocation = extractFieldApiUsageLocation(node);
                    if (fieldApiUsageLocation != null) {
                        fieldApiUsageLocationList.add(fieldApiUsageLocation);
                    }
                }
            }
        }
        return super.visit(node);
    }

    @Override
    public boolean visit(QualifiedName node) {
        IBinding bind = node.resolveBinding();
        if (bind instanceof IVariableBinding variableBinding &&
                ((IVariableBinding) bind).isField()) {
            ITypeBinding typeBinding = variableBinding.getType();
            if (typeBinding != null) {
                String fieldName = bind.getName();
                String fieldClassName = ClassUtil.removeGenericType(typeBinding.getQualifiedName());
                if (isEqualField(fieldName, apiSignature.getFieldName())) {
                    FieldApiUsageLocation fieldApiUsageLocation = extractFieldApiUsageLocation(node);
                    if (fieldApiUsageLocation != null) {
                        fieldApiUsageLocationList.add(fieldApiUsageLocation);
                    }
                }
            }
        }
        return super.visit(node);
    }


    @Override
    public boolean visit(SimpleName node) {
        IBinding b = node.resolveBinding();
        if (b instanceof IVariableBinding iVariableBinding) {
            if (iVariableBinding.isField() && isWriteAccess(node, iVariableBinding)) {
                String qualifierTypeName = getQualifierTypeName(node);
                if (qualifierTypeName != null) {
                    String fieldName = iVariableBinding.getName();
                    if (isEqualField(fieldName, apiSignature.getFieldName())) {
                        FieldApiUsageLocation fieldApiUsageLocation = extractFieldApiUsageLocation(node);
                        if (fieldApiUsageLocation != null) {
                            fieldApiUsageLocationList.add(fieldApiUsageLocation);
                        }
                    }
                }
            }
        }
        return super.visit(node);
    }

    // Returns the fully qualified type name of the qualifier (e.g., "com.foo.Bar")
    // for expressions like `config.lifo`. Returns null if it can't be resolved.
    static String getQualifierTypeName(ASTNode lifoSimpleName) {
        ASTNode parent = lifoSimpleName.getParent();

        // 1) config.lifo  => usually a QualifiedName
        if (parent instanceof QualifiedName) {
            Name qualifier = ((QualifiedName) parent).getQualifier(); // "config"
            IBinding qb = qualifier.resolveBinding();
            if (qb instanceof IVariableBinding) {
                ITypeBinding t = ((IVariableBinding) qb).getType();
                return t != null ? t.getQualifiedName() : null;
            } else if (qb instanceof ITypeBinding) {
                // static access like TypeName.FIELD
                return ((ITypeBinding) qb).getQualifiedName();
            }
        }

        // 2) expr().lifo / this.config.lifo  => FieldAccess
        if (parent instanceof FieldAccess) {
            Expression q = ((FieldAccess) parent).getExpression();
            ITypeBinding t = q.resolveTypeBinding();
            return t != null ? t.getQualifiedName() : null;
        }

        // 3) Implicit this.lifo (no dot) => take the enclosing type
        ASTNode cur = lifoSimpleName;
        while (cur != null && !(cur instanceof TypeDeclaration)) cur = cur.getParent();
        if (cur instanceof TypeDeclaration) {
            ITypeBinding t = ((TypeDeclaration) cur).resolveBinding();
            return t != null ? t.getQualifiedName() : null;
        }
        return null;
    }

    // Decide if this SimpleName is in a write position.
    // We treat ++/-- as write; for assignments, we climb to the Assignment node
    // and compare the LHS field binding with the current field binding.
    private boolean isWriteAccess(SimpleName name, IVariableBinding fieldBinding) {
        ASTNode p = name.getParent();

        // 1) ++lifo / --lifo (prefix) are writes
        if (p instanceof PrefixExpression) {
            PrefixExpression.Operator op = ((PrefixExpression) p).getOperator();
            return (op == PrefixExpression.Operator.INCREMENT ||
                    op == PrefixExpression.Operator.DECREMENT);
        }
        // 2) lifo++ / lifo-- (postfix) are writes
        if (p instanceof PostfixExpression) {
            return true;
        }

        // 3) lifo = ... or config.lifo = ...
        // The SimpleName may be nested inside QualifiedName/FieldAccess on the LHS.
        // Walk up to the Assignment and compare its LHS binding with ours.
        ASTNode cur = name;
        while (p != null && !(p instanceof Assignment) && !(p instanceof Statement)) {
            cur = p;
            p = p.getParent();
        }
        if (p instanceof Assignment) {
            Expression lhs = ((Assignment) p).getLeftHandSide();
            IVariableBinding lhsField = resolveFieldBinding(lhs);
            return fieldBinding.equals(lhsField);
        }

        // Default: treat as read
        return false;
    }

    // Resolve a field binding from an expression (QualifiedName / FieldAccess / SimpleName).
    private IVariableBinding resolveFieldBinding(Expression expr) {
        if (expr instanceof QualifiedName) {
            IBinding b = ((QualifiedName) expr).resolveBinding();
            return (b instanceof IVariableBinding) ? (IVariableBinding) b : null;
        } else if (expr instanceof FieldAccess) {
            return ((FieldAccess) expr).resolveFieldBinding();
        } else if (expr instanceof SimpleName) {
            IBinding b = ((SimpleName) expr).resolveBinding();
            return (b instanceof IVariableBinding) ? (IVariableBinding) b : null;
        }
        return null;
    }

    private FieldApiUsageLocation extractFieldApiUsageLocation(ASTNode node) {
        // extract field usage from the field declaration
        FieldDeclaration ancestorFieldDeclaration = findAncestorFieldDeclaration(node);
        if (ancestorFieldDeclaration != null) {
            FieldApiUsageLocation fieldApiUsageLocation = new FieldApiUsageLocation();
            compilationUnit.getLineNumber(node.getStartPosition());
            int startOffset = node.getStartPosition();
            int endOffset = startOffset + node.getLength() - 1;
            fieldApiUsageLocation.setApiType(ApiTypeEnum.FIELD);
            fieldApiUsageLocation.setCompilationUnit(compilationUnit);
            fieldApiUsageLocation.setStartLineNumber(compilationUnit.getLineNumber(startOffset));
            fieldApiUsageLocation.setEndLineNumber(compilationUnit.getLineNumber(endOffset));
            fieldApiUsageLocation.setTargetApiSignature(apiSignature);
            fieldApiUsageLocation.setLocatedFile(codeFile);
            fieldApiUsageLocation.setFieldDeclaration(ancestorFieldDeclaration);

            ApiSignature locatedApiSignature = nodeToApiSignatureDef(ancestorFieldDeclaration);
            fieldApiUsageLocation.setLocatedApiSignature(locatedApiSignature);
            return fieldApiUsageLocation;
        }

        // extract field usage from the method declaration
        MethodDeclaration ancestorMethodDeclaration = findAncestorMethodDeclaration(node);
        if (ancestorMethodDeclaration != null) {
            FieldApiUsageLocation fieldApiUsageLocation = new FieldApiUsageLocation();
            compilationUnit.getLineNumber(node.getStartPosition());
            int startOffset = node.getStartPosition();
            int endOffset = startOffset + node.getLength() - 1;
            fieldApiUsageLocation.setApiType(ApiTypeEnum.FIELD);
            fieldApiUsageLocation.setCompilationUnit(compilationUnit);
            fieldApiUsageLocation.setStartLineNumber(compilationUnit.getLineNumber(startOffset));
            fieldApiUsageLocation.setEndLineNumber(compilationUnit.getLineNumber(endOffset));
            fieldApiUsageLocation.setTargetApiSignature(apiSignature);
            fieldApiUsageLocation.setLocatedFile(codeFile);
            fieldApiUsageLocation.setMethodDeclaration(ancestorMethodDeclaration);

            ApiSignature locatedApiSignature = nodeToApiSignatureDef(ancestorMethodDeclaration);
            fieldApiUsageLocation.setLocatedApiSignature(locatedApiSignature);
            return fieldApiUsageLocation;
        }
        return null;
    }

    private boolean isEqualField(String actualFieldName, String exceptedFieldName) {

        return Objects.equals(exceptedFieldName, actualFieldName);
    }

    @Override
    public List<ApiLocation> getApiLocations() {
        return new ArrayList<>(fieldApiUsageLocationList);
    }
}

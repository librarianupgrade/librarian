package com.librarian.brokenapi.analyzer;

import cn.hutool.core.annotation.PropIgnore;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.file.FileReader;
import com.librarian.common.enums.ApiTypeEnum;
import com.librarian.common.util.JDTUtil;
import lombok.Getter;
import lombok.Setter;
import org.eclipse.jface.text.BadLocationException;

import java.util.Objects;
import java.util.Set;

@Getter
@Setter
public class BrokenApiUsage {
    @PropIgnore
    private Set<String> SPECIAL_ERROR_TYPE = Set.of("MethodMustOverrideOrImplement", "AbstractMethodMustBeImplemented");

    private BrokenApi brokenApi;

    private String brokenStatement;

    private String trimmedBrokenStatement;

    private String brokenContent; // code with syntax correct structure

    @PropIgnore
    private String slicedBrokenCode; // sliced code with compilation error

    @PropIgnore
    private String fingerprint; // to check whether two broken api usage is equal

    @PropIgnore
    private ApiTypeEnum brokenApiType;

    @PropIgnore
    private ApiSignature apiSignature;

    /**
     * This field is used to distinguish each broken API error.
     * Since different APIs may contain different broken API error, this field helps to more accurately differentiate each broken API error.
     */
    @PropIgnore
    private String apiNameErrorPresent;

    public static BrokenApiUsage extractFromBrokenApi(BrokenApi brokenApi) throws BadLocationException {
        BrokenApiUsage brokenApiUsage = new BrokenApiUsage();
        brokenApiUsage.setBrokenApi(brokenApi);
        ApiSignature apiSignature = brokenApi.getApiSignature();
        brokenApiUsage.setApiSignature(apiSignature);
        if (apiSignature != null) {
            brokenApiUsage.setBrokenApiType(apiSignature.getBrokenApiType());
        }

        String sourceCode = new FileReader(brokenApi.getFilePath()).readString();

        // retrieve the statement contained the broken api usage
        Integer errorLineNumber = brokenApi.getErrorLineNumber();
        String brokenStatement = JDTUtil.getStatementByLineNumber(sourceCode, errorLineNumber);
        brokenApiUsage.setBrokenStatement(brokenStatement);

        if (brokenStatement != null) {
            brokenApiUsage.setTrimmedBrokenStatement(brokenStatement.replaceAll("\\s+", ""));
        }

        // retrieve the content contained the broken api usage is done in the `FixEngine`
        // brokenApiUsage.setBrokenContent(brokenContent);

        // generate the fingerprint for the broken api usage
        String fingerprint = BrokenApiUsageSignatureGenerator.generateFingerprint(brokenApiUsage);
        brokenApiUsage.setFingerprint(fingerprint);

        // get the api name contains the broken api error
        String apiNameErrorPresent = BrokenApiUsageSignatureGenerator.generateApiNameErrorPresent(brokenApiUsage);
        brokenApiUsage.setApiNameErrorPresent(apiNameErrorPresent);

        return brokenApiUsage;
    }


    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        BrokenApiUsage that = (BrokenApiUsage) o;
        if (SPECIAL_ERROR_TYPE.contains(this.brokenApi.getErrorType())) {
            return Objects.equals(this.fingerprint, that.fingerprint) &&
                    Objects.equals(this.trimmedBrokenStatement, that.trimmedBrokenStatement) &&
                    Objects.equals(this.brokenApi.getFilePath(), that.brokenApi.getFilePath()) &&
                    CollUtil.isEqualList(this.brokenApi.getArguments(), that.brokenApi.getArguments()) &&
                    Objects.equals(this.apiNameErrorPresent, that.apiNameErrorPresent);
        } else {
            return Objects.equals(this.fingerprint, that.fingerprint) &&
                    Objects.equals(this.trimmedBrokenStatement, that.trimmedBrokenStatement) &&
                    Objects.equals(this.brokenApi.getFilePath(), that.brokenApi.getFilePath()) &&
                    Objects.equals(this.apiNameErrorPresent, that.apiNameErrorPresent);
        }
    }

    @Override
    public int hashCode() {
        int hashCode = 0;
        hashCode = 31 * hashCode + Objects.hashCode(fingerprint);
        hashCode = 31 * hashCode + Objects.hashCode(trimmedBrokenStatement);
        hashCode = 31 * hashCode + Objects.hashCode(brokenApi.getFilePath());
        // To distinguish certain special types of errors
        if (SPECIAL_ERROR_TYPE.contains(this.brokenApi.getErrorType())) {
            hashCode = 31 * hashCode + brokenApi.getArguments().hashCode();
        }
        hashCode = 31 * hashCode + Objects.hashCode(apiNameErrorPresent);
        return hashCode;
    }

    @Override
    public String toString() {
        return "BrokenApiUsage{" +
                "errorResult=" + brokenApi +
                ", apiSignature=" + apiSignature +
                '}';
    }
}

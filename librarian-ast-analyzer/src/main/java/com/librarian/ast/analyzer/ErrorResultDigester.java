package com.librarian.ast.analyzer;

import com.librarian.ast.analyzer.domain.ErrorResult;
import com.librarian.common.util.HashUtil;

import java.util.ArrayList;
import java.util.List;

public class ErrorResultDigester {
    public static Long hashError(ErrorResult errorResult) {
        List<String> arguments = errorResult.getArguments();
        String joinedArguments = String.join("|", arguments);
        List<String> elementList = new ArrayList<>();
        elementList.add(errorResult.getFilePath());
        elementList.add(errorResult.getErrorType());
        elementList.add(joinedArguments);
        String join = String.join("#", elementList);
        return HashUtil.hashString(join);
    }
}

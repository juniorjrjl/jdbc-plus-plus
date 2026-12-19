package br.com.jdbcpp.processor.service.dao.statement.param;

import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import com.palantir.javapoet.ArrayTypeName;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static java.util.Objects.isNull;
import static java.util.Objects.requireNonNull;

public class ClassParamResolver implements StatementParamResolver {

    private final String methodName;
    private final Map<String, List<ParamInfo>> classPropertyMap;
    private final List<ParamInfo> collectionParams;

    public ClassParamResolver(final String methodName,
                              final Map<String, List<ParamInfo>> classPropertyMap,
                              final List<ParamInfo> collectionParams) {
        this.methodName = methodName;
        this.classPropertyMap = classPropertyMap;
        this.collectionParams = collectionParams;
    }

    @Override
    public String resolveParamPath(final String queryParamName) {
        final var selectedParam = getParams(queryParamName);

        final var root = selectedParam.getFirst().getConvertMethod();
        return root + "." + selectedParam.stream()
                .skip(1)
                .map(p -> p.getConvertMethod() + "()")
                .collect(Collectors.joining("."));
    }

    @Override
    public SimpleParamInfo getParamInfo(final String queryParamName) {
        return (SimpleParamInfo) getParams(queryParamName).getLast();
    }

    @Override
    public void buildCollectionSizes(final MethodSpec.Builder methodBuilder,
                                     final List<String> sql) {
        final List<String> paramsAmountName = new ArrayList<>();
        for (final var listParam : collectionParams){
            final var paramAmountName = listParam.getName() + "size";
            final var containerType = requireNonNull(
                    listParam.getContainerType(),
                    "Container type is null"
            );
            if (TypeName.get(containerType) instanceof ArrayTypeName){
                methodBuilder.addStatement("final var $N = $N.length", paramAmountName, listParam.getName());
            } else {
                methodBuilder.addStatement("final var $N = $N.size()", paramAmountName, listParam.getName());
            }
            paramsAmountName.add(paramAmountName);
        }
        final var sqlStatement = new ArrayList<>(sql);
        methodBuilder.addStatement(
                "final var preStatement = new $T($S)",
                StringBuilder.class,
                sqlStatement.removeFirst()
        );
        final var preStatementAppend = "preStatement.append($S)";
        for (final var amount : paramsAmountName){
            methodBuilder.addStatement(preStatementAppend, "(?");
            methodBuilder.beginControlFlow("if ($N > 1)", amount);
            methodBuilder.addStatement("preStatement.append($S.repeat($N - 1))", ", ?", amount);
            methodBuilder.endControlFlow();
            methodBuilder.addStatement(preStatementAppend, ")");
            methodBuilder.addStatement(preStatementAppend, sqlStatement.removeFirst());
        }
        if (!sqlStatement.isEmpty()) {
            methodBuilder.addStatement(preStatementAppend, sqlStatement.removeFirst());
        }
    }

    private List<ParamInfo> getParams(final String queryParamName) {
        for (final var paramInfos : classPropertyMap.values()) {
            if (((SimpleParamInfo) paramInfos.getLast()).getQueryParamName().equals(queryParamName)) {
                return paramInfos;
            }
        }

        final var params = classPropertyMap.get(queryParamName);
        if (isNull(params)) {
            final var message = String.format("Param %s not found in method %s", queryParamName, methodName);
            throw new IllegalArgumentException(message);
        }
        return params;
    }

}

package br.com.jdbcpp.processor.service.dao.statement;

import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import br.com.jdbcpp.processor.dto.statement.StatementInfo;
import br.com.jdbcpp.processor.dto.statement.StatementParam;
import br.com.jdbcpp.processor.service.dao.statement.param.StatementParamResolver;
import br.com.jdbcpp.processor.util.JDBCUtil;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.stream.Collectors;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static java.util.Objects.requireNonNull;

public class StatementInputBuilder {

    public void build(final MethodSpec.Builder methodBuilder,
                      final List<ParamInfo> params,
                      @Nullable
                      final OperationCustomize operationCustomize,
                      final StatementInfo statementInfo,
                      final StatementParamResolver statementResolver,
                      final String statementVar) {
        if (isNull(operationCustomize)) {
            buildInputParams(methodBuilder, statementInfo, statementResolver, statementVar);
            return;
        }

        if (nonNull(operationCustomize.inputMap())) {
            buildInputParamFullCustom(methodBuilder, params, operationCustomize, statementVar);
            return;
        }

        if (operationCustomize.inputMapRange().isEmpty()) {
            buildInputParams(methodBuilder, statementInfo, statementResolver, statementVar);
            return;
        }

        buildInputParamsWithCustomColumns(
                methodBuilder,
                params,
                operationCustomize,
                statementInfo,
                statementResolver,
                statementVar
        );
    }

    private void buildInputParamFullCustom(final MethodSpec.Builder methodBuilder,
                                           final List<ParamInfo> params,
                                           final OperationCustomize operationCustomize,
                                           final String statementVar) {
        methodBuilder.addStatement(
                "$N($L)",
                operationCustomize.inputMap(),
                fullCustomArgs(statementVar, params)
        );
    }

    private void buildInputParams(final MethodSpec.Builder methodBuilder,
                                  final StatementInfo statementInfo,
                                  final StatementParamResolver statementResolver,
                                  final String statementVar) {
        methodBuilder.addStatement("var paramIndex = 1");
        for (final var param : statementInfo.params()) {
            emitParamBinding(methodBuilder, param, statementResolver, statementVar, "paramIndex++");
        }
    }

    private void buildInputParamsWithCustomColumns(final MethodSpec.Builder methodBuilder,
                                                   final List<ParamInfo> params,
                                                   final OperationCustomize operationCustomize,
                                                   final StatementInfo statementInfo,
                                                   final StatementParamResolver statementResolver,
                                                   final String statementVar) {
        methodBuilder.addStatement("var paramIndex = 1");
        final var sqlParams = statementInfo.params();
        final var inputMapRangePlan = new InputMapRangePlan(operationCustomize.inputMapRange(), sqlParams.size());
        var sqlParamIndex = 0;
        var statementParamPosition = 1;

        while (sqlParamIndex < sqlParams.size()) {
            final var range = inputMapRangePlan.rangeStartingAt(statementParamPosition);
            if (nonNull(range)) {
                methodBuilder.addStatement(
                        "$L($L,$L)",
                        range.method(),
                        fullCustomArgs(statementVar, params),
                        statementParamPosition
                );

                final var columnsCovered = inputMapRangePlan.columnsCovered(range);
                methodBuilder.addStatement("paramIndex += $L", columnsCovered);
                statementParamPosition += columnsCovered;
                sqlParamIndex += columnsCovered;
                continue;
            }

            emitParamBinding(
                    methodBuilder,
                    sqlParams.get(sqlParamIndex),
                    statementResolver,
                    statementVar,
                    "paramIndex++"
            );
            statementParamPosition++;
            sqlParamIndex++;
        }
    }

    private static String fullCustomArgs(final String statementVar, final List<ParamInfo> params) {
        return statementVar + ", " + params.stream()
                .map(ParamInfo::getName)
                .collect(Collectors.joining(", "));
    }

    private void emitParamBinding(final MethodSpec.Builder methodBuilder,
                                  final StatementParam statementParam,
                                  final StatementParamResolver statementResolver,
                                  final String statementVar,
                                  final String paramIndexExpression) {
        final var leafParam = statementResolver.getParamInfo(statementParam.name());
        final var path = statementResolver.resolveParamPath(statementParam.name());

        if (isNull(leafParam.getContainerType())) {
            final var stmtSetter = JDBCUtil.getPrepareStatementSetter(
                    path,
                    leafParam.getCustomType(),
                    setterType(leafParam),
                    statementVar,
                    paramIndexExpression
            );
            methodBuilder.addStatement(stmtSetter);
        } else {
            methodBuilder.beginControlFlow("for (final var x : $N)", path);
            final var stmtSetter = JDBCUtil.getPrepareStatementSetter(
                    "x",
                    leafParam.getCustomType(),
                    setterType(leafParam),
                    statementVar,
                    paramIndexExpression
            );
            methodBuilder.addStatement(stmtSetter);
            methodBuilder.endControlFlow();
        }
    }

    private static TypeName setterType(final SimpleParamInfo leafParam) {
        return TypeName.get(leafParam.isCustomEnum() ?
                requireNonNull(leafParam.getEnumMethodType()) :
                leafParam.getType());
    }

}

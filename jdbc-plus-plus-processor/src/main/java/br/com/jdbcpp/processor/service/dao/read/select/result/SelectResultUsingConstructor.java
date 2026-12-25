package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.result.ConstructorStrategy;
import br.com.jdbcpp.processor.util.JDBCUtil;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;
import org.jspecify.annotations.Nullable;

import javax.lang.model.type.TypeMirror;
import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;
import static java.util.Objects.requireNonNull;

public class SelectResultUsingConstructor {

    public void build(final List<ConstructorStrategy> strategies,
                      final String objectResultName,
                      final TypeMirror returnType,
                      final String resultSetVar,
                      final MethodSpec.Builder builder,
                      @Nullable
                      final OperationCustomize operationCustomize) {
        final var constructorCode = new StringBuilder("final var $L = new $T(");
        if (isNull(operationCustomize) || operationCustomize.columnMapRange().isEmpty()) {
            withoutCustomization(strategies, objectResultName, returnType, resultSetVar, builder, constructorCode);
        } else {
            withPartialCustomization(strategies, objectResultName, returnType, resultSetVar, builder, constructorCode, operationCustomize.columnMapRange());
        }
    }

    private static void withoutCustomization(final List<ConstructorStrategy> strategies,
                                             final String objectResultName,
                                             final TypeMirror returnType,
                                             final String resultSetVar,
                                             final MethodSpec.Builder builder,
                                             final StringBuilder constructorCode) {
        final var rsVarNames = new String[strategies.size()];
        for (int i = 0; i < strategies.size(); i++) {
            final var strategy = strategies.get(i);
            final var rsVarName = JDBCUtil.getResultSetGetter(
                    strategy.getCustomReturnType(),
                    TypeName.get(strategy.getType()),
                    ResultColumnAccessor.columnAccessor(strategy),
                    resultSetVar,
                    strategy.getName(),
                    true,
                    builder);
            rsVarNames[i] = rsVarName;
            if (i > 0) {
                constructorCode.append(", ");
            }
            constructorCode.append("$L");
        }
        constructorCode.append(")");
        emitConstructorStatement(builder, objectResultName, returnType, constructorCode, List.of(rsVarNames));
    }

    private static void withPartialCustomization(final List<ConstructorStrategy> strategies,
                                                 final String objectResultName,
                                                 final TypeMirror returnType,
                                                 final String resultSetVar,
                                                 final MethodSpec.Builder builder,
                                                 final StringBuilder constructorCode,
                                                 final List<ColumnMapRangeInfo> columnMapRange) {
        final var plan = ColumnMapRangePlan.of(strategies.size(), columnMapRange);
        final var rsVarNames = new ArrayList<String>();
        for (final var segment : plan.segments()) {
            for (var offset = 0; offset < segment.columnsCovered(); offset++) {
                final var strategyIndex = segment.strategyIndex() + offset;
                final var strategy = strategies.get(strategyIndex);
                final String rsVarName;
                if (segment.isCustomRange()) {
                    final var range = requireNonNull(segment.range());
                    rsVarName = JDBCUtil.getResultSetVarName(strategy.getName());
                    builder.addStatement(
                            "final var $L = $L($L, $L)",
                            rsVarName,
                            range.method(),
                            resultSetVar,
                            strategyIndex + 1
                    );
                } else {
                    rsVarName = JDBCUtil.getResultSetGetter(
                            strategy.getCustomReturnType(),
                            TypeName.get(strategy.getType()),
                            ResultColumnAccessor.columnAccessor(strategy),
                            resultSetVar,
                            strategy.getName(),
                            true,
                            builder);
                }

                if (!rsVarNames.isEmpty()) {
                    constructorCode.append(", ");
                }
                rsVarNames.add(rsVarName);
                constructorCode.append("$L");
            }
        }
        constructorCode.append(")");
        emitConstructorStatement(builder, objectResultName, returnType, constructorCode, rsVarNames);
    }

    private static void emitConstructorStatement(final MethodSpec.Builder builder,
                                                 final String objectResultName,
                                                 final TypeMirror returnType,
                                                 final StringBuilder constructorCode,
                                                 final List<String> rsVarNames) {
        final var params = new Object[rsVarNames.size() + 2];
        params[0] = objectResultName;
        params[1] = TypeName.get(returnType);
        System.arraycopy(rsVarNames.toArray(), 0, params, 2, rsVarNames.size());
        builder.addStatement(constructorCode.toString(), params);
    }

}

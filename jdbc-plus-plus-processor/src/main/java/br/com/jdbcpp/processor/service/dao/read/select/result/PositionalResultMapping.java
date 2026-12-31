package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.result.ConstructorStrategy;
import br.com.jdbcpp.processor.util.JDBCUtil;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;
import static java.util.Objects.requireNonNull;

final class PositionalResultMapping {

    private PositionalResultMapping() {
    }

    static List<String> map(final List<ConstructorStrategy> strategies,
                            final String resultSetVar,
                            final MethodSpec.Builder builder,
                            @Nullable final OperationCustomize operationCustomize) {
        if (isNull(operationCustomize) || operationCustomize.columnMapRange().isEmpty()) {
            return withoutCustomization(strategies, resultSetVar, builder);
        }
        return withPartialCustomization(
                strategies,
                resultSetVar,
                builder,
                operationCustomize.columnMapRange()
        );
    }

    static String placeholders(final int count) {
        final var placeholders = new StringBuilder();
        for (var i = 0; i < count; i++) {
            if (i > 0) {
                placeholders.append(", ");
            }
            placeholders.append("$L");
        }
        return placeholders.toString();
    }

    private static List<String> withoutCustomization(final List<ConstructorStrategy> strategies,
                                                     final String resultSetVar,
                                                     final MethodSpec.Builder builder) {
        final var rsVarNames = new ArrayList<String>(strategies.size());
        for (final var strategy : strategies) {
            rsVarNames.add(JDBCUtil.getResultSetGetter(
                    strategy.getCustomReturnType(),
                    TypeName.get(strategy.getType()),
                    ResultColumnAccessor.columnAccessor(strategy),
                    resultSetVar,
                    strategy.getName(),
                    true,
                    builder));
        }
        return rsVarNames;
    }

    private static List<String> withPartialCustomization(final List<ConstructorStrategy> strategies,
                                                         final String resultSetVar,
                                                         final MethodSpec.Builder builder,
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
                rsVarNames.add(rsVarName);
            }
        }
        return rsVarNames;
    }

}

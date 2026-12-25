package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.result.SetterStrategy;
import br.com.jdbcpp.processor.util.JDBCUtil;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;
import org.jspecify.annotations.Nullable;

import javax.lang.model.type.TypeMirror;
import java.util.List;

import static java.util.Objects.isNull;
import static java.util.Objects.requireNonNull;

public class SelectResultUsingSetter {

    public void build(final List<SetterStrategy> strategies,
                      final String objectResultName,
                      final TypeMirror returnType,
                      final String resultSetVar,
                      final MethodSpec.Builder builder,
                      @Nullable
                      final OperationCustomize operationCustomize) {
        builder.addStatement("final var $L = new $T()", objectResultName, TypeName.get(returnType));
        if (isNull(operationCustomize) || operationCustomize.columnMapRange().isEmpty()) {
            withoutCustomization(strategies, objectResultName, resultSetVar, builder);
        } else {
            withPartialCustomization(strategies, objectResultName, resultSetVar, builder, operationCustomize.columnMapRange());
        }
    }

    private void withoutCustomization(final List<SetterStrategy> strategies,
                                      final String objectResultName,
                                      final String resultSetVar,
                                      final MethodSpec.Builder builder) {
        for (final var strategy : strategies) {
            final var rsValue = getResultSetValue(strategy, resultSetVar, builder);
            builder.addStatement("$L.$N($L)", objectResultName, strategy.getMethodName(), rsValue);
        }
    }

    private void withPartialCustomization(final List<SetterStrategy> strategies,
                                          final String objectResultName,
                                          final String resultSetVar,
                                          final MethodSpec.Builder builder,
                                          final List<ColumnMapRangeInfo> columnMapRange) {
        final var plan = ColumnMapRangePlan.of(strategies.size(), columnMapRange);
        for (final var segment : plan.segments()) {
            for (var offset = 0; offset < segment.columnsCovered(); offset++) {
                final var strategyIndex = segment.strategyIndex() + offset;
                final var strategy = strategies.get(strategyIndex);
                final String rsValue;
                if (segment.isCustomRange()) {
                    final var range = requireNonNull(segment.range());
                    rsValue = JDBCUtil.getResultSetVarName(strategy.getName());
                    builder.addStatement(
                            "final var $L = $L($L, $L)",
                            rsValue,
                            range.method(),
                            resultSetVar,
                            strategyIndex + 1
                    );
                } else {
                    rsValue = getResultSetValue(strategy, resultSetVar, builder);
                }
                builder.addStatement("$L.$N($L)", objectResultName, strategy.getMethodName(), rsValue);
            }
        }
    }

    private String getResultSetValue(final SetterStrategy strategy,
                                     final String resultSetVar,
                                     final MethodSpec.Builder builder) {
        return JDBCUtil.getResultSetGetter(
                strategy.getCustomReturnType(),
                TypeName.get(strategy.getType()),
                ResultColumnAccessor.columnAccessor(strategy),
                resultSetVar,
                strategy.getName(),
                true,
                builder);
    }

}

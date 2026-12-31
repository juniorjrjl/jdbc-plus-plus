package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.result.BuilderStrategyInfo;
import br.com.jdbcpp.processor.dto.result.SetterStrategy;
import br.com.jdbcpp.processor.util.JDBCUtil;
import com.palantir.javapoet.ClassName;
import com.palantir.javapoet.CodeBlock;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;
import org.jspecify.annotations.Nullable;

import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;
import static java.util.Objects.requireNonNull;

public class SelectResultUsingBuilder {

    public void build(final List<SetterStrategy> strategies,
                      final BuilderStrategyInfo builderInfo,
                      final String objectResultName,
                      final TypeMirror returnType,
                      final String resultSetVar,
                      final MethodSpec.Builder builder,
                      @Nullable
                      final OperationCustomize operationCustomize) {
        final var rsVarNames = mapResultSetValues(
                strategies,
                resultSetVar,
                builder,
                operationCustomize
        );
        final var targetElement = (TypeElement) ((DeclaredType) returnType).asElement();
        final var chain = CodeBlock.builder();
        if (builderInfo.factoryHasTypeParameters()
                && !((DeclaredType) returnType).getTypeArguments().isEmpty()) {
            chain.add(
                    "$T.<$L>$N()",
                    ClassName.get(targetElement),
                    typeArguments((DeclaredType) returnType),
                    builderInfo.factoryMethod()
            );
        } else {
            chain.add("$T.$N()", ClassName.get(targetElement), builderInfo.factoryMethod());
        }
        for (var i = 0; i < strategies.size(); i++) {
            chain.add(
                    "\n    .$N($L)",
                    strategies.get(i).getMethodName(),
                    rsVarNames.get(i)
            );
        }
        chain.add("\n    .$N()", builderInfo.terminalMethod());
        builder.addStatement("final var $L = $L", objectResultName, chain.build());
    }

    private List<String> mapResultSetValues(final List<SetterStrategy> strategies,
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

    private List<String> withoutCustomization(final List<SetterStrategy> strategies,
                                              final String resultSetVar,
                                              final MethodSpec.Builder builder) {
        final var rsVarNames = new ArrayList<String>(strategies.size());
        for (final var strategy : strategies) {
            rsVarNames.add(getResultSetValue(strategy, resultSetVar, builder));
        }
        return rsVarNames;
    }

    private List<String> withPartialCustomization(final List<SetterStrategy> strategies,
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
                    rsVarName = getResultSetValue(strategy, resultSetVar, builder);
                }
                rsVarNames.add(rsVarName);
            }
        }
        return rsVarNames;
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

    private static CodeBlock typeArguments(final DeclaredType type) {
        final var arguments = type.getTypeArguments().stream()
                .map(argument -> CodeBlock.of("$T", TypeName.get(argument)))
                .toList();
        return CodeBlock.join(arguments, ", ");
    }

}

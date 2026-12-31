package br.com.jdbcpp.processor.dto.method;

import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;
import br.com.jdbcpp.processor.dto.result.BuilderStrategyInfo;
import br.com.jdbcpp.processor.dto.result.SelectReturnStrategy;
import org.jspecify.annotations.Nullable;

import java.util.List;

public sealed interface SelectMethodInfoBuilder<T extends MethodInfo>
        permits SelectNullableMethodInfo.SelectNullableMethodInfoBuilder,
        SelectOptionalMethodInfo.SelectOptionalMethodInfoBuilder,
        SelectCollectionMethodInfo.SelectCollectionMethodInfoBuilder {

    SelectMethodInfoBuilder<T> withStrategies(final List<SelectReturnStrategy<?>> strategies);

    SelectMethodInfoBuilder<T> withStrategy(final SelectReturnStrategy<?> strategy);

    SelectMethodInfoBuilder<T> withStrategyType(final ResultBuildStrategyType strategyType);

    SelectMethodInfoBuilder<T> withStaticFactoryMethod(@Nullable final String staticFactoryMethod);

    SelectMethodInfoBuilder<T> withBuilderInfo(@Nullable final BuilderStrategyInfo builderInfo);

    T build();

}

package br.com.jdbcpp.processor.dto.method;

import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.result.BuilderStrategyInfo;
import br.com.jdbcpp.processor.dto.result.ConstructorStrategy;
import br.com.jdbcpp.processor.dto.result.SelectReturnStrategy;
import br.com.jdbcpp.processor.dto.result.SetterStrategy;
import br.com.jdbcpp.processor.dto.result.SimpleResultStrategy;
import br.com.jdbcpp.processor.dto.statement.StatementInfo;
import br.com.jdbcpp.processor.service.dao.read.select.result.ResultSetInfo;
import org.jspecify.annotations.Nullable;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.type.TypeMirror;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static java.util.Objects.isNull;
import static java.util.Objects.requireNonNull;

public non-sealed class SelectNullableMethodInfo extends MethodInfo implements ResultSetInfo {

    private final List<SelectReturnStrategy<?>> strategies;
    private final ResultBuildStrategyType strategyType;
    @Nullable
    private final String staticFactoryMethod;
    @Nullable
    private final BuilderStrategyInfo builderInfo;

    private SelectNullableMethodInfo(final String name,
                                     final TypeMirror returnType,
                                     final List<ParamInfo> params,
                                     final Map<String, List<ParamInfo>> classPropertyMap,
                                     @Nullable final StatementInfo statement,
                                     @Nullable final String statementFactory,
                                     final TypeMirror packException,
                                     final List<SelectReturnStrategy<?>> strategies,
                                     final List<? extends AnnotationMirror> annotations,
                                     @Nullable
                                     final OperationCustomize operationCustomize,
                                     final ResultBuildStrategyType strategyType,
                                     @Nullable
                                     final String staticFactoryMethod,
                                     @Nullable
                                     final BuilderStrategyInfo builderInfo) {
        super(name, returnType, params, classPropertyMap, statement, statementFactory, packException, annotations, operationCustomize);
        this.strategies = strategies;
        this.strategyType = strategyType;
        this.staticFactoryMethod = staticFactoryMethod;
        this.builderInfo = builderInfo;
    }

    public ResultBuildStrategyType getStrategyType() {
        return strategyType;
    }

    @SuppressWarnings("unchecked")
    public List<ConstructorStrategy> getConstructorStrategies() {
        if (strategyType != ResultBuildStrategyType.CONSTRUCTOR) {
            return List.of();
        }
        return (List<ConstructorStrategy>) (List<?>) strategies;
    }

    @SuppressWarnings("unchecked")
    public List<ConstructorStrategy> getStaticFactoryStrategies() {
        if (strategyType != ResultBuildStrategyType.STATIC_FACTORY) {
            return List.of();
        }
        return (List<ConstructorStrategy>) (List<?>) strategies;
    }

    @Nullable
    public String getStaticFactoryMethod() {
        return staticFactoryMethod;
    }

    @Nullable
    public BuilderStrategyInfo getBuilderInfo() {
        return builderInfo;
    }

    @SuppressWarnings("unchecked")
    public List<SetterStrategy> getBuilderStrategies() {
        if (strategyType != ResultBuildStrategyType.BUILDER) {
            return List.of();
        }
        return (List<SetterStrategy>) (List<?>) strategies;
    }

    @SuppressWarnings("unchecked")
    public List<SetterStrategy> getSetterStrategies() {
        if (strategyType != ResultBuildStrategyType.SETTER) {
            return List.of();
        }
        return (List<SetterStrategy>) (List<?>) strategies;
    }

    @SuppressWarnings("unchecked")
    public List<SimpleResultStrategy> getSimpleResultStrategies() {
        if (strategyType != ResultBuildStrategyType.SIMPLE_RESULT) {
            return List.of();
        }
        return (List<SimpleResultStrategy>) (List<?>) strategies;
    }

    public static non-sealed class SelectNullableMethodInfoBuilder extends MethodInfo.MethodInfoBuilder
            implements SelectMethodInfoBuilder<SelectNullableMethodInfo> {

        private final List<SelectReturnStrategy<?>> strategies = new ArrayList<>();
        @Nullable
        private ResultBuildStrategyType strategyType;
        @Nullable
        private String staticFactoryMethod;
        @Nullable
        private BuilderStrategyInfo builderInfo;

        public SelectNullableMethodInfoBuilder(final MethodInfoBuilder baseBuilder) {
            this.name = baseBuilder.name;
            this.returnType = baseBuilder.returnType;
            this.params.addAll(baseBuilder.params);
            this.classPropertyMap.putAll(baseBuilder.classPropertyMap);
            this.statement = baseBuilder.statement;
            this.statementFactory = baseBuilder.statementFactory;
            this.packException = baseBuilder.packException;
            this.annotations = baseBuilder.annotations;
            this.operationCustomize = baseBuilder.operationCustomize;
        }

        public SelectNullableMethodInfoBuilder withStrategies(final List<SelectReturnStrategy<?>> strategies) {
            this.strategies.addAll(strategies);
            return this;
        }

        public SelectNullableMethodInfoBuilder withStrategy(final SelectReturnStrategy<?> strategy) {
            this.strategies.add(strategy);
            return this;
        }

        public SelectNullableMethodInfoBuilder withStrategyType(final ResultBuildStrategyType strategyType) {
            this.strategyType = strategyType;
            return this;
        }

        public SelectNullableMethodInfoBuilder withStaticFactoryMethod(@Nullable final String staticFactoryMethod) {
            this.staticFactoryMethod = staticFactoryMethod;
            return this;
        }

        public SelectNullableMethodInfoBuilder withBuilderInfo(@Nullable final BuilderStrategyInfo builderInfo) {
            this.builderInfo = builderInfo;
            return this;
        }

        public SelectNullableMethodInfo build() {
            return new SelectNullableMethodInfo(
                    requireNonNull(name, "name is required"),
                    requireNonNull(returnType, "returnType is required"),
                    params,
                    classPropertyMap,
                    statement,
                    statementFactory,
                    requireNonNull(packException, "packException is required"),
                    strategies,
                    isNull(annotations) ? Collections.emptyList() : annotations,
                    operationCustomize,
                    requireNonNull(strategyType, "strategyType is required"),
                    staticFactoryMethod,
                    builderInfo
            );
        }

    }

}

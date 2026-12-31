package br.com.jdbcpp.processor.service.dao.read.select.result;

import com.palantir.javapoet.MethodSpec;

import static java.util.Objects.isNull;
import static java.util.Objects.requireNonNull;

public final class SelectResultSetDelegator {

    private final SelectResultUsingConstructor constructor;
    private final SelectResultUsingSetter setter;
    private final SelectResultSimpleResult simpleResult;
    private final SelectResultSimpleResultList simpleResultList;
    private final SelectResultUsingStaticFactory staticFactory;
    private final SelectResultUsingBuilder builderResult;

    public SelectResultSetDelegator(final SelectResultUsingConstructor constructor,
                                    final SelectResultUsingSetter setter,
                                    final SelectResultSimpleResult simpleResult,
                                    final SelectResultSimpleResultList simpleResultList,
                                    final SelectResultUsingStaticFactory staticFactory,
                                    final SelectResultUsingBuilder builderResult) {
        this.constructor = constructor;
        this.setter = setter;
        this.simpleResult = simpleResult;
        this.simpleResultList = simpleResultList;
        this.staticFactory = staticFactory;
        this.builderResult = builderResult;
    }

    public void build(final ResultSetInfo resultSetInfo,
                      final String objectResultName,
                      final String resultSetVar,
                      final MethodSpec.Builder builder){
        final var operationCustomize = resultSetInfo.getOperationCustomize();
        if (!isNull(operationCustomize) && !isNull(operationCustomize.fullColumnMap())) {
            builder.addStatement(
                    "final var $L = $L($L)",
                    objectResultName,
                    operationCustomize.fullColumnMap(),
                    resultSetVar
            );
            return;
        }

        switch (resultSetInfo.getStrategyType()){
            case CONSTRUCTOR -> constructor.build(
                    resultSetInfo.getConstructorStrategies(),
                    objectResultName,
                    resultSetInfo.getReturnType(),
                    resultSetVar,
                    builder,
                    resultSetInfo.getOperationCustomize()
            );
            case SETTER -> setter.build(
                    resultSetInfo.getSetterStrategies(),
                    objectResultName,
                    resultSetInfo.getReturnType(),
                    resultSetVar,
                    builder,
                    resultSetInfo.getOperationCustomize()
            );
            case STATIC_FACTORY -> staticFactory.build(
                    resultSetInfo.getStaticFactoryStrategies(),
                    requireNonNull(resultSetInfo.getStaticFactoryMethod()),
                    objectResultName,
                    resultSetInfo.getReturnType(),
                    resultSetVar,
                    builder,
                    resultSetInfo.getOperationCustomize()
            );
            case BUILDER -> builderResult.build(
                    resultSetInfo.getBuilderStrategies(),
                    requireNonNull(resultSetInfo.getBuilderInfo()),
                    objectResultName,
                    resultSetInfo.getReturnType(),
                    resultSetVar,
                    builder,
                    resultSetInfo.getOperationCustomize()
            );
            case SIMPLE_RESULT -> {
                if (isNull(resultSetInfo.getContainerReturnTypeMirror())) {
                    simpleResult.build(
                            resultSetInfo.getSimpleResultStrategies(),
                            objectResultName,
                            resultSetVar,
                            builder
                    );
                } else {
                    simpleResultList.build(
                            resultSetInfo.getSimpleResultStrategies(),
                            resultSetVar,
                            builder
                    );
                }
            }
        }

    }

}

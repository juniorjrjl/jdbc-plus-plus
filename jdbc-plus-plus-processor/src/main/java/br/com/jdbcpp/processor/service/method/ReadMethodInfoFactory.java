package br.com.jdbcpp.processor.service.method;

import br.com.jdbcpp.api.method.customize.FullColumnMap;
import br.com.jdbcpp.api.method.read.Query;
import br.com.jdbcpp.api.method.read.ResultBuildStrategy;
import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;
import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectCollectionMethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectMethodInfoBuilder;
import br.com.jdbcpp.processor.dto.method.SelectOptionalMethodInfo;
import br.com.jdbcpp.processor.dto.result.SelectReturnStrategy;
import br.com.jdbcpp.processor.dto.result.SimpleResultStrategy;
import br.com.jdbcpp.processor.exception.InvalidSelectResultMappingException;
import br.com.jdbcpp.processor.service.statement.StatementInfoFactory;
import br.com.jdbcpp.processor.util.CollectionUtil;
import br.com.jdbcpp.processor.util.TypeUtil;
import org.jspecify.annotations.Nullable;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Types;
import java.util.Collection;
import java.util.function.Supplier;

import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.CONSTRUCTOR;
import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.SETTER;
import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.SIMPLE_RESULT;
import static br.com.jdbcpp.processor.dto.method.QueryType.COLLECTION;
import static br.com.jdbcpp.processor.dto.method.QueryType.NULLABLE;
import static br.com.jdbcpp.processor.dto.method.QueryType.OPTIONAL;
import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static java.util.Objects.requireNonNull;

public class ReadMethodInfoFactory {

    private final Types types;
    private final BuildConstructorStrategy buildConstructorStrategy;
    private final BuildSetterStrategy buildSetterStrategy;
    private final TypeUtil typeUtil;
    private final CollectionUtil collectionUtil;
    private final TypeMirror nullReadException;
    private final TypeMirror sqlException;
    private final TypeMirror collection;

    public ReadMethodInfoFactory(final Types types,
                                 final BuildConstructorStrategy buildConstructorStrategy,
                                 final BuildSetterStrategy buildSetterStrategy,
                                 final TypeUtil typeUtil,
                                 final CollectionUtil collectionUtil,
                                 final TypeMirror nullReadException,
                                 final TypeMirror sqlException,
                                 final TypeMirror collection) {
        this.types = types;
        this.buildConstructorStrategy = buildConstructorStrategy;
        this.buildSetterStrategy = buildSetterStrategy;
        this.typeUtil = typeUtil;
        this.collectionUtil = collectionUtil;
        this.nullReadException = nullReadException;
        this.sqlException = sqlException;
        this.collection = collection;
    }

    public MethodInfo create(final MethodInfo.MethodInfoBuilder builder,
                             final ExecutableElement method,
                             final Query query,
                             final TypeMirror packException
    ) throws InvalidSelectResultMappingException {
        final var analysis = analyze(method);

        final var methodExceptionThrow = types.isSameType(nullReadException, packException) ?
                sqlException :
                packException;

        final var methodInfoBuilder = builder.withReturnType(analysis.resultType())
                .withPackException(methodExceptionThrow);

        if (!builder.hasStatementFactory()) {
            methodInfoBuilder.withStatement(StatementInfoFactory.create(query.value()));
        }

        final SelectMethodInfoBuilder<?> selectMethodInfoBuilder;
        if (analysis.isCollection()) {
            selectMethodInfoBuilder = methodInfoBuilder
                    .<SelectCollectionMethodInfo.SelectCollectionMethodInfoBuilder>asReadType(COLLECTION)
                    .withInstanceContainer(requireNonNull(
                            analysis.collectionImplementationType(),
                            "instanceContainer is required"
                    ))
                    .withContainerReturnTypeMirror(requireNonNull(
                            analysis.containerType(),
                            "containerReturnTypeMirror is required"
                    ));
        } else if (analysis.isOptional()) {
            selectMethodInfoBuilder = methodInfoBuilder
                    .<SelectOptionalMethodInfo.SelectOptionalMethodInfoBuilder>asReadType(OPTIONAL)
                    .withContainerReturnTypeMirror(analysis.containerType());
        } else {
            selectMethodInfoBuilder = methodInfoBuilder.asReadType(NULLABLE);
        }

        if (nonNull(method.getAnnotation(FullColumnMap.class))) {
            return selectMethodInfoBuilder
                    .withStrategyType(SIMPLE_RESULT)
                    .build();
        }

        final var resultBuildStrategy = method.getAnnotation(ResultBuildStrategy.class);
        final var useSimpleResult = !needStrategyToSelectReturn(analysis.resultType()) ||
                (nonNull(resultBuildStrategy) &&
                        resultBuildStrategy.value() == SIMPLE_RESULT &&
                        !typeUtil.isRecord(analysis.resultType()));

        return useSimpleResult ?
                simpleSelectResult(selectMethodInfoBuilder, analysis.resultType()) :
                objectSelectResult(selectMethodInfoBuilder, method, analysis.resultType());
    }

    private ReadReturnAnalysis analyze(final ExecutableElement method) {
        final var methodReturnType = method.getReturnType();
        final var typeArguments = methodReturnType instanceof DeclaredType declaredType ?
                declaredType.getTypeArguments() :
                java.util.List.<TypeMirror>of();
        final var hasTypeArguments = !typeArguments.isEmpty();
        final var resultType = hasTypeArguments ? typeArguments.getFirst() : methodReturnType;
        final var containerType = hasTypeArguments ? methodReturnType : null;
        final var collectionImplementationType =
                resolveCollectionImplementationType(method, methodReturnType, resultType, hasTypeArguments);
        return new ReadReturnAnalysis(resultType, containerType, collectionImplementationType);
    }

    @Nullable
    private TypeMirror resolveCollectionImplementationType(final ExecutableElement method,
                                                          final TypeMirror methodReturnType,
                                                          final TypeMirror resultType,
                                                          final boolean hasTypeArguments) {
        if (collectionUtil.isNotCollectionType(methodReturnType) || !hasTypeArguments) {
            return null;
        }

        final var resultBuildStrategy = method.getAnnotation(ResultBuildStrategy.class);
        if (isNull(resultBuildStrategy)) {
            return methodReturnType;
        }

        @SuppressWarnings("rawtypes")
        final Supplier<Class<? extends Collection>> containerType =
                resultBuildStrategy::collectionImplementationResult;
        final var builtType = typeUtil.buildContainerTypeMirror(containerType, resultType);
        return types.isSameType(types.erasure(builtType), types.erasure(collection)) ?
                methodReturnType :
                builtType;
    }

    private MethodInfo objectSelectResult(final SelectMethodInfoBuilder<?> selectMethodInfoBuilder,
                                          final ExecutableElement method,
                                          final TypeMirror returnType)
            throws InvalidSelectResultMappingException {
        final var resultBuildStrategy = method.getAnnotation(ResultBuildStrategy.class);
        final var strategyType = determineStrategyType(returnType, resultBuildStrategy);
        final var typeElement = (TypeElement) types.asElement(returnType);
        final var methodName = method.getSimpleName().toString();
        final var strategies = strategyType == CONSTRUCTOR ?
                buildConstructorStrategy.generateStrategyInfo(returnType, methodName) :
                buildSetterStrategy.generateStrategyInfo(typeElement);
        return selectMethodInfoBuilder
                .withStrategies(strategies)
                .withStrategyType(strategyType)
                .build();
    }

    private MethodInfo simpleSelectResult(final SelectMethodInfoBuilder<?> selectMethodInfoBuilder,
                                          final TypeMirror returnType) {
        var genericType = collectionUtil.getCollectionElementType(returnType);
        if (isNull(genericType)) {
            genericType = typeUtil.getOptionalType(returnType);
        }
        final SelectReturnStrategy<SimpleResultStrategy> strategy =
                new SimpleResultStrategy(returnType, genericType);
        return selectMethodInfoBuilder
                .withStrategy(strategy)
                .withStrategyType(SIMPLE_RESULT)
                .build();
    }

    private boolean needStrategyToSelectReturn(final TypeMirror returnType) {
        if (typeUtil.isSimpleType(returnType)) {
            return false;
        }

        if (!collectionUtil.isCollectionType(returnType)) {
            return true;
        }

        final var elementType = collectionUtil.getCollectionElementType(returnType);
        return nonNull(elementType) && typeUtil.isNotSimpleType(elementType);
    }

    private ResultBuildStrategyType determineStrategyType(final TypeMirror returnType,
                                                          @Nullable
                                                          final ResultBuildStrategy resultBuildStrategy) {
        if (typeUtil.isRecord(returnType)) {
            return CONSTRUCTOR;
        }

        if (nonNull(resultBuildStrategy)) {
            return resultBuildStrategy.value();
        }

        return SETTER;
    }

    private record ReadReturnAnalysis(TypeMirror resultType,
                                      @Nullable TypeMirror containerType,
                                      @Nullable TypeMirror collectionImplementationType) {

        boolean isCollection() {
            return nonNull(collectionImplementationType);
        }

        boolean isOptional() {
            return nonNull(containerType) && isNull(collectionImplementationType);
        }
    }

}

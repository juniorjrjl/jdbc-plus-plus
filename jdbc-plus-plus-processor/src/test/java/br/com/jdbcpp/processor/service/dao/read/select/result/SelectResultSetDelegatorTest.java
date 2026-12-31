package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;
import br.com.jdbcpp.processor.dto.ParamKind;
import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.QueryType;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.method.SelectCollectionMethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectNullableMethodInfo;
import br.com.jdbcpp.processor.dto.result.BuilderStrategyInfo;
import br.com.jdbcpp.processor.dto.result.ConstructorStrategy;
import br.com.jdbcpp.processor.dto.result.SelectReturnStrategy;
import br.com.jdbcpp.processor.dto.result.SetterStrategy;
import br.com.jdbcpp.processor.dto.result.SimpleResultStrategy;
import br.com.jdbcpp.processor.dto.statement.StatementInfo;
import com.palantir.javapoet.MethodSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import util.extension.Fixture;
import util.extension.MicroProcessorExtension;
import util.extension.ProcessingEnv;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.type.TypeMirror;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/read/select/result/SelectResultSetDelegatorTest.txt",
        packageName = "com.example"
)
class SelectResultSetDelegatorTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldDelegateConstructorStrategy() {
        final var strategy = new ConstructorStrategy(
                "id",
                type(String.class),
                ParamKind.JAVA_TYPE,
                List.of(),
                null,
                null,
                null
        );
        final var resultSetInfo = nullableMethod(
                ResultBuildStrategyType.CONSTRUCTOR,
                List.<SelectReturnStrategy<?>>of(strategy),
                type("com.example.SelectResultSetDelegatorTest.User")
        );
        final var methodBuilder = methodBuilder();

        createDelegator().build(resultSetInfo, "model", "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsId = rs.getString("id");
                  final var model = new com.example.SelectResultSetDelegatorTest.User(rsId);
                }
                """);
    }

    @Test
    void shouldDelegateStaticFactoryStrategy() {
        final var strategy = new ConstructorStrategy(
                "id",
                type(String.class),
                ParamKind.JAVA_TYPE,
                List.of(),
                null,
                null,
                null
        );
        final var resultSetInfo = nullableMethod(
                ResultBuildStrategyType.STATIC_FACTORY,
                List.<SelectReturnStrategy<?>>of(strategy),
                type("com.example.SelectResultSetDelegatorTest.User"),
                "from"
        );
        final var methodBuilder = methodBuilder();

        createDelegator().build(resultSetInfo, "model", "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsId = rs.getString("id");
                  final var model = com.example.SelectResultSetDelegatorTest.User.from(rsId);
                }
                """);
    }

    @Test
    void shouldDelegateSetterStrategy() {
        final var strategy = new SetterStrategy(
                "setId",
                null,
                "id",
                type(String.class),
                ParamKind.JAVA_TYPE,
                List.of(),
                null,
                null
        );
        final var resultSetInfo = nullableMethod(
                ResultBuildStrategyType.SETTER,
                List.<SelectReturnStrategy<?>>of(strategy),
                type("com.example.SelectResultSetDelegatorTest.User")
        );
        final var methodBuilder = methodBuilder();

        createDelegator().build(resultSetInfo, "model", "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = new com.example.SelectResultSetDelegatorTest.User();
                  final var rsId = rs.getString("id");
                  model.setId(rsId);
                }
                """);
    }

    @Test
    void shouldDelegateBuilderStrategy() {
        final var strategy = new SetterStrategy(
                "id",
                null,
                "id",
                type(String.class),
                ParamKind.JAVA_TYPE,
                List.of(),
                null,
                null
        );
        final var resultSetInfo = nullableMethodWithBuilder(
                ResultBuildStrategyType.BUILDER,
                List.<SelectReturnStrategy<?>>of(strategy),
                type("com.example.SelectResultSetDelegatorTest.User")
        );
        final var methodBuilder = methodBuilder();

        createDelegator().build(resultSetInfo, "model", "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsId = rs.getString("id");
                  final var model = com.example.SelectResultSetDelegatorTest.User.builder()
                          .id(rsId)
                          .build();
                }
                """);
    }

    @Test
    void shouldBypassBuilderStrategyWithFullColumnMap() {
        final var operationCustomize = new OperationCustomize(null, null, "mapUser", List.of(), List.of());
        final var resultSetInfo = nullableMethod(
                ResultBuildStrategyType.BUILDER,
                List.of(),
                type("com.example.SelectResultSetDelegatorTest.User"),
                operationCustomize
        );
        final var methodBuilder = methodBuilder();

        createDelegator().build(resultSetInfo, "model", "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = mapUser(rs);
                }
                """);
    }

    private SelectNullableMethodInfo nullableMethodWithBuilder(
            final ResultBuildStrategyType strategyType,
            final List<SelectReturnStrategy<?>> strategies,
            final TypeMirror returnType) {
        final SelectNullableMethodInfo.SelectNullableMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectUser")
                .withReturnType(returnType)
                .withStatement(new StatementInfo(List.of("SELECT id FROM users"), List.of()))
                .withPackException(type(SQLException.class))
                .withAnnotations(List.of())
                .asReadType(QueryType.NULLABLE);
        return builder
                .withStrategyType(strategyType)
                .withStrategies(strategies)
                .withBuilderInfo(new BuilderStrategyInfo("builder", "", "", "build"))
                .build();
    }

    @Test
    void shouldDelegateSimpleResultWithoutContainer() {
        final var resultSetInfo = nullableMethod(
                ResultBuildStrategyType.SIMPLE_RESULT,
                List.<SelectReturnStrategy<?>>of(new SimpleResultStrategy(type(String.class), null)),
                type(String.class)
        );
        final var methodBuilder = methodBuilder();

        createDelegator().build(resultSetInfo, "model", "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = rs.getString(1);
                }
                """);
    }

    @Test
    void shouldDelegateSimpleResultWithContainer() {
        final var resultSetInfo = collectionMethod(
                List.<SelectReturnStrategy<?>>of(new SimpleResultStrategy(type(String.class), null))
        );
        final var methodBuilder = methodBuilder();

        createDelegator().build(resultSetInfo, "model", "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = rs.getString(1);
                }
                """);
    }

    @Test
    void shouldDelegateToFullColumnMapForSingleResult() {
        final var operationCustomize = new OperationCustomize(null, null, "mapUser", List.of(), List.of());
        final var resultSetInfo = nullableMethod(
                ResultBuildStrategyType.SIMPLE_RESULT,
                List.of(),
                type("com.example.SelectResultSetDelegatorTest.User"),
                operationCustomize
        );
        final var methodBuilder = methodBuilder();

        createDelegator().build(resultSetInfo, "model", "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = mapUser(rs);
                }
                """);
    }

    @Test
    void shouldDelegateToFullColumnMapForCollectionResult() {
        final var operationCustomize = new OperationCustomize(null, null, "mapUser", List.of(), List.of());
        final var resultSetInfo = collectionMethod(
                List.of(),
                operationCustomize
        );
        final var methodBuilder = methodBuilder();

        createDelegator().build(resultSetInfo, "model", "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = mapUser(rs);
                }
                """);
    }

    private SelectResultSetDelegator createDelegator() {
        return new SelectResultSetDelegator(
                new SelectResultUsingConstructor(),
                new SelectResultUsingSetter(),
                new SelectResultSimpleResult(),
                new SelectResultSimpleResultList(),
                new SelectResultUsingStaticFactory(),
                new SelectResultUsingBuilder()
        );
    }

    private SelectNullableMethodInfo nullableMethod(final ResultBuildStrategyType strategyType,
                                                    final List<SelectReturnStrategy<?>> strategies,
                                                    final TypeMirror returnType) {
        final SelectNullableMethodInfo.SelectNullableMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectUser")
                .withReturnType(returnType)
                .withStatement(new StatementInfo(List.of("SELECT id FROM users"), List.of()))
                .withPackException(type(SQLException.class))
                .withAnnotations(List.of())
                .asReadType(QueryType.NULLABLE);
        return builder
                .withStrategyType(strategyType)
                .withStrategies(strategies)
                .build();
    }

    private SelectNullableMethodInfo nullableMethod(final ResultBuildStrategyType strategyType,
                                                    final List<SelectReturnStrategy<?>> strategies,
                                                    final TypeMirror returnType,
                                                    final String staticFactoryMethod) {
        final SelectNullableMethodInfo.SelectNullableMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectUser")
                .withReturnType(returnType)
                .withStatement(new StatementInfo(List.of("SELECT id FROM users"), List.of()))
                .withPackException(type(SQLException.class))
                .withAnnotations(List.of())
                .asReadType(QueryType.NULLABLE);
        return builder
                .withStrategyType(strategyType)
                .withStrategies(strategies)
                .withStaticFactoryMethod(staticFactoryMethod)
                .build();
    }

    private SelectNullableMethodInfo nullableMethod(final ResultBuildStrategyType strategyType,
                                                    final List<SelectReturnStrategy<?>> strategies,
                                                    final TypeMirror returnType,
                                                    final OperationCustomize operationCustomize) {
        final SelectNullableMethodInfo.SelectNullableMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectUser")
                .withReturnType(returnType)
                .withStatement(new StatementInfo(List.of("SELECT id FROM users"), List.of()))
                .withPackException(type(SQLException.class))
                .withAnnotations(List.of())
                .withOperationCustomize(operationCustomize)
                .asReadType(QueryType.NULLABLE);
        return builder
                .withStrategyType(strategyType)
                .withStrategies(strategies)
                .build();
    }

    private SelectCollectionMethodInfo collectionMethod(final List<SelectReturnStrategy<?>> strategies,
                                                        final OperationCustomize operationCustomize) {
        final var stringType = type(String.class);
        final SelectCollectionMethodInfo.SelectCollectionMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectUsers")
                .withReturnType(stringType)
                .withStatement(new StatementInfo(List.of("SELECT id FROM users"), List.of()))
                .withPackException(type(SQLException.class))
                .withAnnotations(List.of())
                .withOperationCustomize(operationCustomize)
                .asReadType(QueryType.COLLECTION);
        return builder
                .withStrategyType(ResultBuildStrategyType.SIMPLE_RESULT)
                .withStrategies(strategies)
                .withContainerReturnTypeMirror(parameterizedType(List.class, stringType))
                .withInstanceContainer(parameterizedType(ArrayList.class, stringType))
                .build();
    }

    private SelectCollectionMethodInfo collectionMethod(final List<SelectReturnStrategy<?>> strategies) {
        final var stringType = type(String.class);
        final SelectCollectionMethodInfo.SelectCollectionMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectUsers")
                .withReturnType(stringType)
                .withStatement(new StatementInfo(List.of("SELECT id FROM users"), List.of()))
                .withPackException(type(SQLException.class))
                .withAnnotations(List.of())
                .asReadType(QueryType.COLLECTION);
        return builder
                .withStrategyType(ResultBuildStrategyType.SIMPLE_RESULT)
                .withStrategies(strategies)
                .withContainerReturnTypeMirror(parameterizedType(List.class, stringType))
                .withInstanceContainer(parameterizedType(ArrayList.class, stringType))
                .build();
    }

    private static MethodSpec.Builder methodBuilder() {
        return MethodSpec.methodBuilder("test").returns(void.class);
    }

    private TypeMirror parameterizedType(final Class<?> rawType, final TypeMirror elementType) {
        final var typeElement = processingEnv.getElementUtils().getTypeElement(rawType.getCanonicalName());
        return processingEnv.getTypeUtils().getDeclaredType(typeElement, elementType);
    }

    private TypeMirror type(final Class<?> type) {
        return type(type.getCanonicalName());
    }

    private TypeMirror type(final String canonicalName) {
        return processingEnv.getElementUtils().getTypeElement(canonicalName).asType();
    }

}

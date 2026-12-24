package br.com.jdbcpp.processor.service.dao.statement;

import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;
import br.com.jdbcpp.api.method.write.CommandType;
import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectCollectionMethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectNullableMethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectOptionalMethodInfo;
import br.com.jdbcpp.processor.dto.method.UpdateMethod;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.parameter.ClassParamInfo;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import br.com.jdbcpp.processor.dto.method.QueryType;
import br.com.jdbcpp.processor.dto.statement.StatementInfo;
import br.com.jdbcpp.processor.service.statement.StatementInfoFactory;
import com.palantir.javapoet.MethodSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import util.extension.Fixture;
import util.extension.MicroProcessorExtension;
import util.extension.ProcessingEnv;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/statement/StatementBuilderTest.txt",
        packageName = "com.example"
)
class StatementBuilderTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldReturnStatementCommandVariable() {
        assertThat(createBuilder().getStatementCommandVar()).isEqualTo("statement");
    }

    @Test
    void shouldBuildUnparameterizedWriteStatement() {
        final var methodInfo = updateMethod(
                "deleteUser",
                List.of(),
                Map.of(),
                new StatementInfo(List.of("DELETE FROM users"), List.of()),
                null
        );
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                methodInfo,
                "conn",
                "dataSource.getConnection()",
                "stmt",
                "rs",
                List.of()
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var statement = "DELETE FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement())
                   {
                  }
                }
                """);
    }

    @Test
    void shouldBuildUnparameterizedReadStatements() {
        final var statement = new StatementInfo(List.of("SELECT id FROM users"), List.of());

        for (final var methodInfo : List.of(
                nullableMethod(statement),
                optionalMethod(statement),
                collectionMethod(statement)
        )) {
            final var methodBuilder = methodBuilder();

            createBuilder().build(
                    methodBuilder,
                    methodInfo,
                    "conn",
                    "dataSource.getConnection()",
                    "stmt",
                    "rs",
                    List.of()
            );
            methodBuilder.endControlFlow();

            assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                    void test() {
                      final var statement = "SELECT id FROM users";
                      try(final var conn = dataSource.getConnection();
                      final var stmt = conn.createStatement();
                      final var rs = stmt.executeQuery(statement))
                       {
                      }
                    }
                    """);
        }
    }

    @Test
    void shouldBuildParameterizedStatementWithSimpleParams() {
        final var methodInfo = updateMethod(
                "updateUser",
                List.of(
                        simpleParam("name", type(String.class), "name", "name", false, null, null),
                        simpleParam("id", type(long.class), "id", "id", false, null, null)
                ),
                Map.of(),
                StatementInfoFactory.create("UPDATE users SET name = :name: WHERE id = :id:"),
                null
        );
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                methodInfo,
                "conn",
                "dataSource.getConnection()",
                "stmt",
                "rs",
                List.of("id")
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var statement = "UPDATE users SET name = ? WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement, new String[] { "id" }))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
                    stmt.setLong(paramIndex++, id);
                  }
                }
                """);
    }

    @Test
    void shouldBuildStatementFactoryWithParameters() {
        final var methodInfo = updateFactoryMethod(
                "updateUser",
                List.of(
                        simpleParam("name", type(String.class), "name", "name", false, null, null),
                        simpleParam("id", type(long.class), "id", "id", false, null, null)
                ),
                "buildUpdate"
        );
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                methodInfo,
                "conn",
                "dataSource.getConnection()",
                "stmt",
                "rs",
                List.of()
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  try (final var conn = dataSource.getConnection();
                  final var stmt = buildUpdate(name, id, conn))
                   {
                    if (stmt == null) {
                      throw new java.lang.NullPointerException("Statement factory buildUpdate returned null");
                    }
                  }
                }
                """);
    }

    @Test
    void shouldBuildStatementFactoryWithoutParameters() {
        final var methodInfo = updateFactoryMethod("updateAll", List.of(), "buildUpdateAll");
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                methodInfo,
                "conn",
                "dataSource.getConnection()",
                "stmt",
                "rs",
                List.of("id")
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  try (final var conn = dataSource.getConnection();
                  final var stmt = buildUpdateAll(conn))
                   {
                    if (stmt == null) {
                      throw new java.lang.NullPointerException("Statement factory buildUpdateAll returned null");
                    }
                  }
                }
                """);
    }

    @Test
    void shouldBuildParameterizedStatementWithClassParams() {
        final var root = ClassParamInfo.builder()
                .withName("dto")
                .withType(type(Object.class))
                .withNestedProperties(List.of())
                .withRecordClass(false)
                .withConvertMethod("dto")
                .build();
        final var leaf = simpleParam("id", type(long.class), "id", "id", false, null, null);
        final var methodInfo = updateMethod(
                "updateDto",
                List.of(),
                Map.of("dto", List.of(root, leaf)),
                StatementInfoFactory.create("UPDATE users SET id = :id:"),
                null
        );
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                methodInfo,
                "conn",
                "dataSource.getConnection()",
                "stmt",
                "rs",
                List.of()
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var statement = "UPDATE users SET id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setLong(paramIndex++, dto.id());
                  }
                }
                """);
    }

    private StatementBuilder createBuilder() {
        return new StatementBuilder(
                new UnparameterizedStatement(),
                new PrepareStatement()
        );
    }

    private static MethodSpec.Builder methodBuilder() {
        return MethodSpec.methodBuilder("test").returns(void.class);
    }

    private UpdateMethod updateMethod(final String name,
                                      final List<ParamInfo> params,
                                      final Map<String, List<ParamInfo>> classPropertyMap,
                                      final StatementInfo statement,
                                      final OperationCustomize operationCustomize) {
        final UpdateMethod.UpdateMethodBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(processingEnv.getTypeUtils().getNoType(TypeKind.VOID))
                .withParams(params)
                .withClassPropertyMap(classPropertyMap)
                .withStatement(statement)
                .withPackException(type(SQLException.class))
                .withAnnotations(List.of())
                .withOperationCustomize(operationCustomize)
                .asWriteType(CommandType.UPDATE);
        return builder.withReturnRowsAffected(false).build();
    }

    private UpdateMethod updateFactoryMethod(final String name,
                                             final List<ParamInfo> params,
                                             final String statementFactory) {
        final UpdateMethod.UpdateMethodBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(processingEnv.getTypeUtils().getNoType(TypeKind.VOID))
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatementFactory(statementFactory)
                .withPackException(type(SQLException.class))
                .withAnnotations(List.of())
                .withOperationCustomize(null)
                .asWriteType(CommandType.UPDATE);
        return builder.withReturnRowsAffected(false).build();
    }

    private SelectNullableMethodInfo nullableMethod(final StatementInfo statement) {
        final SelectNullableMethodInfo.SelectNullableMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectUser")
                .withReturnType(type(String.class))
                .withStatement(statement)
                .withPackException(type(SQLException.class))
                .withAnnotations(List.of())
                .asReadType(QueryType.NULLABLE);
        return builder
                .withStrategyType(ResultBuildStrategyType.SIMPLE_RESULT)
                .build();
    }

    private SelectOptionalMethodInfo optionalMethod(final StatementInfo statement) {
        final SelectOptionalMethodInfo.SelectOptionalMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectOptionalUser")
                .withReturnType(type(String.class))
                .withStatement(statement)
                .withPackException(type(SQLException.class))
                .withAnnotations(List.of())
                .asReadType(QueryType.OPTIONAL);
        return builder
                .withStrategyType(ResultBuildStrategyType.SIMPLE_RESULT)
                .withContainerReturnTypeMirror(parameterizedType(Optional.class, type(String.class)))
                .build();
    }

    private SelectCollectionMethodInfo collectionMethod(final StatementInfo statement) {
        final var stringType = type(String.class);
        final SelectCollectionMethodInfo.SelectCollectionMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectUsers")
                .withReturnType(stringType)
                .withStatement(statement)
                .withPackException(type(SQLException.class))
                .withAnnotations(List.of())
                .asReadType(QueryType.COLLECTION);
        return builder
                .withStrategyType(ResultBuildStrategyType.SIMPLE_RESULT)
                .withContainerReturnTypeMirror(parameterizedType(List.class, stringType))
                .withInstanceContainer(parameterizedType(ArrayList.class, stringType))
                .build();
    }

    private SimpleParamInfo simpleParam(final String name,
                                        final TypeMirror paramType,
                                        final String queryParamName,
                                        final String convertMethod,
                                        final boolean customEnum,
                                        final TypeMirror containerType,
                                        final TypeMirror enumMethodType) {
        return SimpleParamInfo.builder()
                .withName(name)
                .withType(paramType)
                .withCustomEnum(customEnum)
                .withContainerType(containerType)
                .withQueryParamName(queryParamName)
                .withConvertMethod(convertMethod)
                .withAnnotations(List.of())
                .withIgnore(false)
                .withEnumMethodType(enumMethodType)
                .build();
    }

    private TypeMirror parameterizedType(final Class<?> rawType, final TypeMirror elementType) {
        final var typeElement = processingEnv.getElementUtils().getTypeElement(rawType.getCanonicalName());
        return processingEnv.getTypeUtils().getDeclaredType(typeElement, elementType);
    }

    private TypeMirror type(final Class<?> type) {
        final var canonicalName = type.isPrimitive() ? type.getName() : type.getCanonicalName();
        if (type.isPrimitive()) {
            return processingEnv.getTypeUtils().getPrimitiveType(TypeKind.valueOf(canonicalName.toUpperCase()));
        }
        return type(canonicalName);
    }

    private TypeMirror type(final String canonicalName) {
        return processingEnv.getElementUtils().getTypeElement(canonicalName).asType();
    }

}

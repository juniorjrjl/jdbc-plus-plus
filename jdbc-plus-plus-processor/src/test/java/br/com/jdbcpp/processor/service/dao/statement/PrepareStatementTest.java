package br.com.jdbcpp.processor.service.dao.statement;

import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import br.com.jdbcpp.processor.dto.statement.StatementInfo;
import br.com.jdbcpp.processor.dto.statement.StatementParam;
import br.com.jdbcpp.processor.service.dao.statement.param.SimpleParamResolver;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/statement/PrepareStatementTest.txt",
        packageName = "com.example"
)
class PrepareStatementTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldEmitSingleLineStatementWithoutKeys() {
        final var statementInfo = new StatementInfo(
                List.of("DELETE FROM users WHERE id = ?"),
                List.of(StatementParam.simple("id"))
        );
        final var methodBuilder = methodBuilder();

        createPrepareStatement().build(
                methodBuilder,
                statementInfo,
                resolver(List.of(), List.of()),
                "conn",
                "dataSource.getConnection()",
                "stmt",
                List.of()
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var statement = "DELETE FROM users WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                  }
                }
                """);
    }

    @Test
    void shouldEmitMultilineStatement() {
        final var statementInfo = new StatementInfo(
                List.of("INSERT INTO users (name)\nVALUES ('test')"),
                List.of()
        );
        final var methodBuilder = methodBuilder();

        createPrepareStatement().build(
                methodBuilder,
                statementInfo,
                resolver(List.of(), List.of()),
                "conn",
                "dataSource.getConnection()",
                "stmt",
                List.of()
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var statement = \"\"\"
                      INSERT INTO users (name)
                      VALUES ('test')\"\"\";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                  }
                }
                """);
    }

    @Test
    void shouldEmitPreStatementForCollectionParams() {
        final var longType = type(Long.class);
        final var idsParam = simpleParam(
                "ids",
                parameterizedType(List.class, longType),
                longType,
                "ids"
        );
        final var userIdsParam = simpleParam(
                "userIds",
                processingEnv.getTypeUtils().getArrayType(longType),
                longType,
                "userIds"
        );
        final var statementInfo = StatementInfoFactory.create(
                "DELETE FROM users WHERE id IN :ids++: AND user_id IN :userIds++:"
        );
        final var resolver = resolver(
                List.of(idsParam, userIdsParam),
                List.of(idsParam, userIdsParam)
        );
        final var methodBuilder = methodBuilder();

        createPrepareStatement().build(
                methodBuilder,
                statementInfo,
                resolver,
                "conn",
                "dataSource.getConnection()",
                "stmt",
                List.of()
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var idsSize = ids.size();
                  final var userIdsSize = userIds.length;
                  final var preStatement = new java.lang.StringBuilder("DELETE FROM users WHERE id IN ");
                  preStatement.append("(?");
                  if (idsSize > 1) {
                    preStatement.append(", ?".repeat(idsSize - 1));
                  }
                  preStatement.append(")");
                  preStatement.append(" AND user_id IN ");
                  preStatement.append("(?");
                  if (userIdsSize > 1) {
                    preStatement.append(", ?".repeat(userIdsSize - 1));
                  }
                  preStatement.append(")");
                  preStatement.append("");
                  final var statement = preStatement.toString();
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                  }
                }
                """);
    }

    @Test
    void shouldPrepareStatementWithNumericKeys() {
        final var methodBuilder = methodBuilder();

        createPrepareStatement().build(
                methodBuilder,
                new StatementInfo(List.of("INSERT INTO users (name) VALUES (?)"), List.of()),
                resolver(List.of(), List.of()),
                "conn",
                "dataSource.getConnection()",
                "stmt",
                List.of("1", "2")
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var statement = "INSERT INTO users (name) VALUES (?)";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement, new int[] { 1, 2 }))
                   {
                  }
                }
                """);
    }

    @Test
    void shouldPrepareStatementWithStringKeys() {
        final var methodBuilder = methodBuilder();

        createPrepareStatement().build(
                methodBuilder,
                new StatementInfo(List.of("INSERT INTO users (name) VALUES (?)"), List.of()),
                resolver(List.of(), List.of()),
                "conn",
                "dataSource.getConnection()",
                "stmt",
                List.of("id", "uuid")
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var statement = "INSERT INTO users (name) VALUES (?)";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement, new String[] { "id", "uuid" }))
                   {
                  }
                }
                """);
    }

    private PrepareStatement createPrepareStatement() {
        return new PrepareStatement();
    }

    private static MethodSpec.Builder methodBuilder() {
        return MethodSpec.methodBuilder("test").returns(void.class);
    }

    private static SimpleParamResolver resolver(final List<SimpleParamInfo> params,
                                                final List<SimpleParamInfo> collectionParams) {
        return new SimpleParamResolver(
                "testMethod",
                params,
                collectionParams.stream().map(ParamInfo.class::cast).toList()
        );
    }

    private SimpleParamInfo simpleParam(final String name,
                                        final TypeMirror type,
                                        final TypeMirror containerType,
                                        final String queryParamName) {
        return SimpleParamInfo.builder()
                .withName(name)
                .withType(type)
                .withCustomEnum(false)
                .withContainerType(containerType)
                .withQueryParamName(queryParamName)
                .withConvertMethod(name)
                .withAnnotations(List.of())
                .withIgnore(false)
                .withEnumMethodType(null)
                .build();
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

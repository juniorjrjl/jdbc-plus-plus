package br.com.jdbcpp.processor.dto.method;

import br.com.jdbcpp.processor.dto.statement.StatementInfo;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import util.extension.Fixture;
import util.extension.MicroProcessorExtension;
import util.extension.ProcessingEnv;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.type.TypeMirror;
import java.util.List;
import java.util.Map;

import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.SIMPLE_RESULT;
import static br.com.jdbcpp.api.method.write.CommandType.DELETE;
import static br.com.jdbcpp.api.method.write.CommandType.INSERT;
import static br.com.jdbcpp.api.method.write.CommandType.UPDATE;
import static br.com.jdbcpp.processor.dto.method.QueryType.COLLECTION;
import static br.com.jdbcpp.processor.dto.method.QueryType.NULLABLE;
import static br.com.jdbcpp.processor.dto.method.QueryType.OPTIONAL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/method/MethodInfoDelegatorTest.txt",
        packageName = "com.example"
)
class MethodInfoTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @ParameterizedTest
    @ValueSource(strings = {"nullable", "optional", "collection", "insert", "update", "delete"})
    void shouldRetainStatementFactoryInEveryMethodInfoSubtype(final String type) {
        final var methodInfo = build(type, null, "buildStatement");

        assertThat(methodInfo.getStatement()).isNull();
        assertThat(methodInfo.getStatementFactory()).isEqualTo("buildStatement");
        assertThat(methodInfo.hasStatementFactory()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"nullable", "optional", "collection", "insert", "update", "delete"})
    void shouldRetainStaticStatementInEveryMethodInfoSubtype(final String type) {
        final var statementInfo = new StatementInfo(List.of("SELECT 1"), List.of());

        final var methodInfo = build(type, statementInfo, null);

        assertThat(methodInfo.getStatement()).isEqualTo(statementInfo);
        assertThat(methodInfo.getStatementFactory()).isNull();
        assertThat(methodInfo.hasStatementFactory()).isFalse();
    }

    @Test
    void shouldTreatBlankStatementFactoryAsAbsent() {
        final var statementInfo = new StatementInfo(List.of("SELECT 1"), List.of());

        final var methodInfo = build("delete", statementInfo, "   ");

        assertThat(methodInfo.getStatement()).isEqualTo(statementInfo);
        assertThat(methodInfo.getStatementFactory()).isNull();
        assertThat(methodInfo.hasStatementFactory()).isFalse();
    }

    @Test
    void shouldRejectStatementFactoryWithStaticStatement() {
        final var statementInfo = new StatementInfo(List.of("SELECT 1"), List.of());

        assertThatThrownBy(() -> build("delete", statementInfo, "buildStatement"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Exactly one of statement or statementFactory");
    }

    @Test
    void shouldRejectMethodInfoWithoutStatementSource() {
        assertThatThrownBy(() -> build("delete", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Exactly one of statement or statementFactory");
    }

    private MethodInfo build(final String type,
                             @Nullable final StatementInfo statementInfo,
                             @Nullable final String statementFactory) {
        final var sqlException = type("java.sql.SQLException");
        final var collection = type("java.util.Collection");
        final var builder = MethodInfo.builder()
                .withName("method")
                .withReturnType(sqlException)
                .withParams(List.of())
                .withClassPropertyMap(Map.of())
                .withPackException(sqlException);

        if (statementInfo != null) {
            builder.withStatement(statementInfo);
        }
        if (statementFactory != null) {
            builder.withStatementFactory(statementFactory);
        }

        return switch (type) {
            case "nullable" -> builder
                    .<SelectNullableMethodInfo.SelectNullableMethodInfoBuilder>asReadType(NULLABLE)
                    .withStrategyType(SIMPLE_RESULT)
                    .build();
            case "optional" -> builder
                    .<SelectOptionalMethodInfo.SelectOptionalMethodInfoBuilder>asReadType(OPTIONAL)
                    .withStrategyType(SIMPLE_RESULT)
                    .withContainerReturnTypeMirror(collection)
                    .build();
            case "collection" -> builder
                    .<SelectCollectionMethodInfo.SelectCollectionMethodInfoBuilder>asReadType(COLLECTION)
                    .withStrategyType(SIMPLE_RESULT)
                    .withContainerReturnTypeMirror(collection)
                    .withInstanceContainer(collection)
                    .build();
            case "insert" -> builder
                    .<InsertMethod.InsertMethodBuilder>asWriteType(INSERT)
                    .withReturnRowsAffected(false)
                    .withDataNameOrIndex(List.of())
                    .build();
            case "update" -> builder
                    .<UpdateMethod.UpdateMethodBuilder>asWriteType(UPDATE)
                    .withReturnRowsAffected(false)
                    .build();
            case "delete" -> builder
                    .<DeleteMethod.DeleteMethodBuilder>asWriteType(DELETE)
                    .withReturnRowsAffected(false)
                    .build();
            default -> throw new IllegalArgumentException("Unknown method info type: " + type);
        };
    }

    private TypeMirror type(final String qualifiedName) {
        return processingEnv.getElementUtils().getTypeElement(qualifiedName).asType();
    }

}

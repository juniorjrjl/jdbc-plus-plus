package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.ParamKind;
import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.result.SetterStrategy;
import com.palantir.javapoet.MethodSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import util.extension.Fixture;
import util.extension.MicroProcessorExtension;
import util.extension.ProcessingEnv;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.type.TypeMirror;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/read/select/result/SelectResultUsingSetterTest.txt",
        packageName = "com.example"
)
class SelectResultUsingSetterTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldBuildSetterWithoutCustomization() {
        final var strategies = List.of(
                strategy("setId", "id", type(String.class), null),
                strategy("setFirstName", "firstName", type(String.class), null)
        );
        final var methodBuilder = methodBuilder();

        new SelectResultUsingSetter().build(
                strategies,
                "model",
                userType(),
                "rs",
                methodBuilder,
                null
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = new com.example.SelectResultUsingSetterTest.User();
                  final var rsId = rs.getString("id");
                  model.setId(rsId);
                  final var rsFirstName = rs.getString("first_name");
                  model.setFirstName(rsFirstName);
                }
                """);
    }

    @Test
    void shouldUseCustomTypeForResultSetGetter() {
        final var strategies = List.of(
                strategy("setId", "id", type(String.class), "long", null)
        );
        final var methodBuilder = methodBuilder();

        new SelectResultUsingSetter().build(
                strategies,
                "model",
                userType(),
                "rs",
                methodBuilder,
                null
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = new com.example.SelectResultUsingSetterTest.User();
                  final var rsId = rs.getLong("id");
                  model.setId(rsId);
                }
                """);
    }

    @Test
    void shouldBuildSetterWithEmptyColumnMapRanges() {
        final var strategies = List.of(strategy("setId", "id", type(String.class), null));
        final var operationCustomize = new OperationCustomize(null, null, null, List.of(), List.of());
        final var methodBuilder = methodBuilder();

        new SelectResultUsingSetter().build(
                strategies,
                "model",
                userType(),
                "rs",
                methodBuilder,
                operationCustomize
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = new com.example.SelectResultUsingSetterTest.User();
                  final var rsId = rs.getString("id");
                  model.setId(rsId);
                }
                """);
    }

    @Test
    void shouldUseResultSetIndexWhenProvided() {
        final var strategies = List.of(strategy("setId", "id", type(String.class), 2));
        final var methodBuilder = methodBuilder();

        new SelectResultUsingSetter().build(
                strategies,
                "model",
                userType(),
                "rs",
                methodBuilder,
                null
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = new com.example.SelectResultUsingSetterTest.User();
                  final var rsId = rs.getString(2);
                  model.setId(rsId);
                }
                """);
    }

    @Test
    void shouldBuildSetterWithPartialCustomization() {
        final var strategies = List.of(
                strategy("setId", "id", type(String.class), null),
                strategy("setName", "name", type(String.class), null),
                strategy("setAge", "age", type(Integer.class), null)
        );
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                null,
                List.of(),
                List.of(new ColumnMapRangeInfo("mapUser", 2, 3))
        );
        final var methodBuilder = methodBuilder();

        new SelectResultUsingSetter().build(
                strategies,
                "model",
                userType(),
                "rs",
                methodBuilder,
                operationCustomize
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = new com.example.SelectResultUsingSetterTest.User();
                  final var rsId = rs.getString("id");
                  model.setId(rsId);
                  final var rsName = mapUser(rs, 2);
                  model.setName(rsName);
                  final var rsAge = mapUser(rs, 3);
                  model.setAge(rsAge);
                }
                """);
    }

    @Test
    void shouldBuildSetterWithCustomizationAtStart() {
        final var strategies = List.of(
                strategy("setId", "id", type(String.class), null),
                strategy("setName", "name", type(String.class), null),
                strategy("setAge", "age", type(Integer.class), null)
        );
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                null,
                List.of(),
                List.of(new ColumnMapRangeInfo("mapUser", 1, 2))
        );
        final var methodBuilder = methodBuilder();

        new SelectResultUsingSetter().build(
                strategies,
                "model",
                userType(),
                "rs",
                methodBuilder,
                operationCustomize
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = new com.example.SelectResultUsingSetterTest.User();
                  final var rsId = mapUser(rs, 1);
                  model.setId(rsId);
                  final var rsName = mapUser(rs, 2);
                  model.setName(rsName);
                  final var rsAge = rs.getInt("age");
                  model.setAge(rsAge);
                }
                """);
    }

    private SetterStrategy strategy(final String methodName,
                                    final String name,
                                    final TypeMirror type,
                                    final Integer resultSetIndex) {
        return strategy(methodName, name, type, null, resultSetIndex);
    }

    private SetterStrategy strategy(final String methodName,
                                    final String name,
                                    final TypeMirror type,
                                    final String customReturnType,
                                    final Integer resultSetIndex) {
        return new SetterStrategy(
                methodName,
                customReturnType,
                name,
                type,
                ParamKind.JAVA_TYPE,
                List.of(),
                null,
                resultSetIndex
        );
    }

    private TypeMirror userType() {
        return type("com.example.SelectResultUsingSetterTest.User");
    }

    private static MethodSpec.Builder methodBuilder() {
        return MethodSpec.methodBuilder("test").returns(void.class);
    }

    private TypeMirror type(final Class<?> type) {
        return type(type.getCanonicalName());
    }

    private TypeMirror type(final String canonicalName) {
        return processingEnv.getElementUtils().getTypeElement(canonicalName).asType();
    }

}

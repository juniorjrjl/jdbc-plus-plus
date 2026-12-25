package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.result.SimpleResultStrategy;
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
        resourcePath = "service/dao/read/select/result/SelectResultSimpleResultTest.txt",
        packageName = "com.example"
)
class SelectResultSimpleResultTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldReadFirstColumnIntoResultVariable() {
        final var strategies = List.of(new SimpleResultStrategy(type(String.class), null));
        final var methodBuilder = methodBuilder();

        new SelectResultSimpleResult().build(
                strategies,
                "model",
                "rs",
                methodBuilder
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = rs.getString(1);
                }
                """);
    }

    @Test
    void shouldUseObjectResultNameAndResultSetVariable() {
        final var strategies = List.of(new SimpleResultStrategy(type(String.class), null));
        final var methodBuilder = methodBuilder();

        new SelectResultSimpleResult().build(
                strategies,
                "value",
                "resultSet",
                methodBuilder
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var value = resultSet.getString(1);
                }
                """);
    }

    @Test
    void shouldUseOnlyFirstStrategy() {
        final var strategies = List.of(
                new SimpleResultStrategy(type(String.class), null),
                new SimpleResultStrategy(type(Integer.class), null)
        );
        final var methodBuilder = methodBuilder();

        new SelectResultSimpleResult().build(
                strategies,
                "model",
                "rs",
                methodBuilder
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = rs.getString(1);
                }
                """);
    }

    @Test
    void shouldReadPrimitiveType() {
        final var intType = processingEnv.getTypeUtils().getPrimitiveType(TypeKind.INT);
        final var strategies = List.of(new SimpleResultStrategy(intType, null));
        final var methodBuilder = methodBuilder();

        new SelectResultSimpleResult().build(
                strategies,
                "model",
                "rs",
                methodBuilder
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = rs.getInt(1);
                }
                """);
    }

    @Test
    void shouldUseObjectGetterForComplexType() {
        final var strategies = List.of(new SimpleResultStrategy(
                type("com.example.SelectResultSimpleResultTest.User"),
                null
        ));
        final var methodBuilder = methodBuilder();

        new SelectResultSimpleResult().build(
                strategies,
                "model",
                "rs",
                methodBuilder
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = rs.getObject(1, com.example.SelectResultSimpleResultTest.User.class);
                }
                """);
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

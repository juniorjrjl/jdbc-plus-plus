package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.result.SimpleResultStrategy;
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
        resourcePath = "service/dao/read/select/result/SelectResultSimpleResultTest.txt",
        packageName = "com.example"
)
class SelectResultSimpleResultTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldBuildObjectAndReadFirstStrategy() {
        final var strategies = List.of(new SimpleResultStrategy(type(String.class), null));
        final var methodBuilder = methodBuilder();

        new SelectResultSimpleResult().build(
                strategies,
                "model",
                type(String.class),
                "rs",
                methodBuilder
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = new java.lang.String();
                  final var rsUnnamed = rs.getString(-1);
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
                type(String.class),
                "resultSet",
                methodBuilder
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var value = new java.lang.String();
                  final var rsUnnamed = resultSet.getString(-1);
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
                type(String.class),
                "rs",
                methodBuilder
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = new java.lang.String();
                  final var rsUnnamed = rs.getString(-1);
                }
                """);
    }

    @Test
    void shouldUseReturnTypeForObjectAndStrategyTypeForRead() {
        final var strategies = List.of(new SimpleResultStrategy(type(String.class), null));
        final var methodBuilder = methodBuilder();

        new SelectResultSimpleResult().build(
                strategies,
                "model",
                type("com.example.SelectResultSimpleResultTest.User"),
                "rs",
                methodBuilder
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = new com.example.SelectResultSimpleResultTest.User();
                  final var rsUnnamed = rs.getString(-1);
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

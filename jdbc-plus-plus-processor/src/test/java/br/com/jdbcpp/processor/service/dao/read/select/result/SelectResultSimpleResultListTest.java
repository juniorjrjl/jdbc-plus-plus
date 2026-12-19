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
        resourcePath = "service/dao/read/select/result/SelectResultSimpleResultListTest.txt",
        packageName = "com.example"
)
class SelectResultSimpleResultListTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldReadFirstStrategyIntoModel() {
        final var strategies = List.of(new SimpleResultStrategy(type(String.class), null));
        final var methodBuilder = methodBuilder();

        new SelectResultSimpleResultList().build(strategies, "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = rs.getString(0);
                }
                """);
    }

    @Test
    void shouldUseProvidedResultSetVariable() {
        final var strategies = List.of(new SimpleResultStrategy(type(Long.class), null));
        final var methodBuilder = methodBuilder();

        new SelectResultSimpleResultList().build(strategies, "resultSet", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = resultSet.getLong(0);
                }
                """);
    }

    @Test
    void shouldUseObjectGetterForComplexType() {
        final var strategies = List.of(new SimpleResultStrategy(
                type("com.example.SelectResultSimpleResultListTest.User"),
                null
        ));
        final var methodBuilder = methodBuilder();

        new SelectResultSimpleResultList().build(strategies, "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = rs.getObject(0, com.example.SelectResultSimpleResultListTest.User.class);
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

        new SelectResultSimpleResultList().build(strategies, "rs", methodBuilder);

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = rs.getString(0);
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

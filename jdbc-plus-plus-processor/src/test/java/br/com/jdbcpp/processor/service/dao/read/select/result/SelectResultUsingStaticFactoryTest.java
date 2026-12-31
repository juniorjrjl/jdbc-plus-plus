package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.ParamKind;
import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.result.ConstructorStrategy;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/read/select/result/SelectResultUsingStaticFactoryTest.txt",
        packageName = "com.example"
)
class SelectResultUsingStaticFactoryTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldBuildStaticFactoryWithoutCustomization() {
        final var strategies = List.of(
                strategy("id", type(String.class), null),
                strategy("firstName", type(String.class), null)
        );
        final var methodBuilder = methodBuilder();

        new SelectResultUsingStaticFactory().build(
                strategies,
                "from",
                "model",
                userType(),
                "rs",
                methodBuilder,
                null
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsId = rs.getString("id");
                  final var rsFirstName = rs.getString("first_name");
                  final var model = com.example.SelectResultUsingStaticFactoryTest.User.from(rsId, rsFirstName);
                }
                """);
    }

    @Test
    void shouldUseCustomTypeForResultSetGetter() {
        final var strategies = List.of(
                strategy("id", type(String.class), "long", null)
        );
        final var methodBuilder = methodBuilder();

        new SelectResultUsingStaticFactory().build(
                strategies,
                "from",
                "model",
                userType(),
                "rs",
                methodBuilder,
                null
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsId = rs.getLong("id");
                  final var model = com.example.SelectResultUsingStaticFactoryTest.User.from(rsId);
                }
                """);
    }

    @Test
    void shouldBuildStaticFactoryWithEmptyColumnMapRanges() {
        final var strategies = List.of(strategy("id", type(String.class), null));
        final var operationCustomize = new OperationCustomize(null, null, null, List.of(), List.of());
        final var methodBuilder = methodBuilder();

        new SelectResultUsingStaticFactory().build(
                strategies,
                "from",
                "model",
                userType(),
                "rs",
                methodBuilder,
                operationCustomize
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsId = rs.getString("id");
                  final var model = com.example.SelectResultUsingStaticFactoryTest.User.from(rsId);
                }
                """);
    }

    @Test
    void shouldUseResultSetIndexWhenProvided() {
        final var strategies = List.of(strategy("age", type(Integer.class), 2));
        final var methodBuilder = methodBuilder();

        new SelectResultUsingStaticFactory().build(
                strategies,
                "from",
                "model",
                userType(),
                "rs",
                methodBuilder,
                null
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsAge = rs.getInt(2);
                  final var model = com.example.SelectResultUsingStaticFactoryTest.User.from(rsAge);
                }
                """);
    }

    @Test
    void shouldBuildStaticFactoryWithPartialCustomization() {
        final var strategies = List.of(
                strategy("id", type(String.class), null),
                strategy("name", type(String.class), null),
                strategy("age", type(Integer.class), null)
        );
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                null,
                List.of(),
                List.of(new ColumnMapRangeInfo("mapUser", 2, 3))
        );
        final var methodBuilder = methodBuilder();

        new SelectResultUsingStaticFactory().build(
                strategies,
                "from",
                "model",
                userType(),
                "rs",
                methodBuilder,
                operationCustomize
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsId = rs.getString("id");
                  final var rsName = mapUser(rs, 2);
                  final var rsAge = mapUser(rs, 3);
                  final var model = com.example.SelectResultUsingStaticFactoryTest.User.from(rsId, rsName, rsAge);
                }
                """);
    }

    @Test
    void shouldBuildStaticFactoryWithCustomizationAtStart() {
        final var strategies = List.of(
                strategy("id", type(String.class), null),
                strategy("name", type(String.class), null),
                strategy("age", type(Integer.class), null)
        );
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                null,
                List.of(),
                List.of(new ColumnMapRangeInfo("mapUser", 1, 2))
        );
        final var methodBuilder = methodBuilder();

        new SelectResultUsingStaticFactory().build(
                strategies,
                "from",
                "model",
                userType(),
                "rs",
                methodBuilder,
                operationCustomize
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsId = mapUser(rs, 1);
                  final var rsName = mapUser(rs, 2);
                  final var rsAge = rs.getInt("age");
                  final var model = com.example.SelectResultUsingStaticFactoryTest.User.from(rsId, rsName, rsAge);
                }
                """);
    }

    @Test
    void shouldRejectColumnRangeExceedingStrategyCount() {
        final var strategies = List.of(
                strategy("id", type(String.class), null),
                strategy("name", type(String.class), null)
        );
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                null,
                List.of(),
                List.of(new ColumnMapRangeInfo("mapUser", 1, 3))
        );

        assertThatThrownBy(() -> new SelectResultUsingStaticFactory().build(
                strategies,
                "from",
                "model",
                userType(),
                "rs",
                methodBuilder(),
                operationCustomize
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Column map range for method mapUser exceeds result column count 2");
    }

    private ConstructorStrategy strategy(final String name,
                                         final TypeMirror type,
                                         final Integer resultSetIndex) {
        return strategy(name, type, null, resultSetIndex);
    }

    private ConstructorStrategy strategy(final String name,
                                         final TypeMirror type,
                                         final String customReturnType,
                                         final Integer resultSetIndex) {
        return new ConstructorStrategy(
                name,
                type,
                ParamKind.JAVA_TYPE,
                List.of(),
                null,
                resultSetIndex,
                customReturnType
        );
    }

    private TypeMirror userType() {
        return type("com.example.SelectResultUsingStaticFactoryTest.User");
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

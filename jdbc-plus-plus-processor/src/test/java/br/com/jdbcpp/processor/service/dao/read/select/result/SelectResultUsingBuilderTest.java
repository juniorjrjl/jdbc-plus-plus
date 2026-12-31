package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.ParamKind;
import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.result.BuilderStrategyInfo;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/read/select/result/SelectResultUsingBuilderTest.txt",
        packageName = "com.example"
)
class SelectResultUsingBuilderTest {

    private static final BuilderStrategyInfo DEFAULT_INFO =
            new BuilderStrategyInfo("builder", "", "", "build");

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldBuildBuilderChainWithoutCustomization() {
        final var strategies = List.of(
                strategy("id", "id", type(String.class), null, null),
                strategy("name", "firstName", type(String.class), null, null)
        );
        final var methodBuilder = methodBuilder();

        new SelectResultUsingBuilder().build(
                strategies,
                DEFAULT_INFO,
                "model",
                userType(),
                "rs",
                methodBuilder,
                null
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsId = rs.getString("id");
                  final var rsName = rs.getString("name");
                  final var model = com.example.SelectResultUsingBuilderTest.User.builder()
                          .id(rsId)
                          .firstName(rsName)
                          .build();
                }
                """);
    }

    @Test
    void shouldUseCustomFactoryAndTerminalMethod() {
        final var strategies = List.of(strategy("id", "withId", type(String.class), null, null));
        final var info = new BuilderStrategyInfo("createBuilder", "with", "", "create");
        final var methodBuilder = methodBuilder();

        new SelectResultUsingBuilder().build(
                strategies,
                info,
                "model",
                userType(),
                "rs",
                methodBuilder,
                null
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsId = rs.getString("id");
                  final var model = com.example.SelectResultUsingBuilderTest.User.createBuilder()
                          .withId(rsId)
                          .create();
                }
                """);
    }

    @Test
    void shouldUseResultSetIndexAndCustomType() {
        final var strategies = List.of(
                strategy("id", "id", type(String.class), "long", 2)
        );
        final var methodBuilder = methodBuilder();

        new SelectResultUsingBuilder().build(
                strategies,
                DEFAULT_INFO,
                "model",
                userType(),
                "rs",
                methodBuilder,
                null
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsId = rs.getLong(2);
                  final var model = com.example.SelectResultUsingBuilderTest.User.builder()
                          .id(rsId)
                          .build();
                }
                """);
    }

    @Test
    void shouldUseColumnMapRangeCustomization() {
        final var strategies = List.of(
                strategy("id", "id", type(String.class), null, null),
                strategy("name", "firstName", type(String.class), null, null)
        );
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                null,
                List.of(),
                List.of(new ColumnMapRangeInfo("mapUser", 2, 2))
        );
        final var methodBuilder = methodBuilder();

        new SelectResultUsingBuilder().build(
                strategies,
                DEFAULT_INFO,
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
                  final var model = com.example.SelectResultUsingBuilderTest.User.builder()
                          .id(rsId)
                          .firstName(rsName)
                          .build();
                }
                """);
    }

    @Test
    void shouldGenerateExplicitTypeArgumentsForGenericBuilderFactory() {
        final var strategies = List.of(strategy("value", "value", type(String.class), null, null));
        final var info = new BuilderStrategyInfo("builder", "", "", "build", true);
        final var methodBuilder = methodBuilder();

        new SelectResultUsingBuilder().build(
                strategies,
                info,
                "model",
                boxOfStringType(),
                "rs",
                methodBuilder,
                null
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var rsValue = rs.getString("value");
                  final var model = com.example.SelectResultUsingBuilderTest.Box.<java.lang.String>builder()
                          .value(rsValue)
                          .build();
                }
                """);
    }

    @Test
    void shouldBuildBuilderWithNoMappedProperties() {
        final var methodBuilder = methodBuilder();

        new SelectResultUsingBuilder().build(
                List.of(),
                DEFAULT_INFO,
                "model",
                userType(),
                "rs",
                methodBuilder,
                null
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var model = com.example.SelectResultUsingBuilderTest.User.builder()
                          .build();
                }
                """);
    }

    @Test
    void shouldRejectColumnRangeExceedingStrategyCount() {
        final var strategies = List.of(strategy("id", "id", type(String.class), null, null));
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                null,
                List.of(),
                List.of(new ColumnMapRangeInfo("mapUser", 1, 2))
        );

        assertThatThrownBy(() -> new SelectResultUsingBuilder().build(
                strategies,
                DEFAULT_INFO,
                "model",
                userType(),
                "rs",
                methodBuilder(),
                operationCustomize
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Column map range for method mapUser exceeds result column count 1");
    }

    private SetterStrategy strategy(final String name,
                                    final String methodName,
                                    final TypeMirror type,
                                    final String customType,
                                    final Integer resultSetIndex) {
        return new SetterStrategy(
                methodName,
                customType,
                name,
                type,
                ParamKind.JAVA_TYPE,
                List.of(),
                null,
                resultSetIndex
        );
    }

    private TypeMirror userType() {
        return type("com.example.SelectResultUsingBuilderTest.User");
    }

    private TypeMirror boxOfStringType() {
        final var box = processingEnv.getElementUtils()
                .getTypeElement("com.example.SelectResultUsingBuilderTest.Box");
        final var stringType = processingEnv.getElementUtils()
                .getTypeElement("java.lang.String")
                .asType();
        return processingEnv.getTypeUtils().getDeclaredType(box, stringType);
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

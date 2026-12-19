package br.com.jdbcpp.processor.service.dao.statement.param;

import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import br.com.jdbcpp.processor.service.statement.StatementInfoFactory;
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
        resourcePath = "service/dao/statement/param/SimpleParamResolverTest.txt",
        packageName = "com.example"
)
class SimpleParamResolverTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldPreferQueryParamNameOverParamName() {
        final var first = simpleParam("foo", "bar", "foo", type(String.class), null, false, null);
        final var second = simpleParam("bar", "baz", "bar", type(String.class), null, false, null);
        final var resolver = resolver(List.of(first, second));

        assertThat(resolver.getParamInfo("bar")).isSameAs(first);
        assertThat(resolver.resolveParamPath("bar")).isEqualTo("foo");
    }

    @Test
    void shouldResolveByParamNameWhenQueryParamNameDoesNotMatch() {
        final var param = simpleParam("name", "userName", "name", type(String.class), null, false, null);
        final var resolver = resolver(List.of(param));

        assertThat(resolver.getParamInfo("name")).isSameAs(param);
        assertThat(resolver.resolveParamPath("name")).isEqualTo("name");
        assertThat(resolver.resolveParamPath("userName")).isEqualTo("name");
    }

    @Test
    void shouldResolveCustomEnumToConvertMethod() {
        final var param = simpleParam(
                "status",
                "status",
                "status.code()",
                type(String.class),
                null,
                true,
                type(String.class)
        );
        final var resolver = resolver(List.of(param));

        assertThat(resolver.resolveParamPath("status")).isEqualTo("status.code()");
    }

    @Test
    void shouldRejectUnknownParam() {
        final var resolver = resolver(List.of());

        assertThatThrownBy(() -> resolver.resolveParamPath("missing"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Param missing not found in method testMethod");
    }

    @Test
    void shouldBuildCollectionSizesForListAndArrayParams() {
        final var longType = type(Long.class);
        final var idsParam = simpleParam(
                "ids",
                "ids",
                "ids",
                parameterizedType(List.class, longType),
                longType,
                false,
                null
        );
        final var userIdsParam = simpleParam(
                "userIds",
                "userIds",
                "userIds",
                processingEnv.getTypeUtils().getArrayType(longType),
                longType,
                false,
                null
        );
        final var statementInfo = StatementInfoFactory.create(
                "DELETE FROM users WHERE id IN :ids++: AND user_id IN :userIds++:"
        );
        final var resolver = new SimpleParamResolver(
                "testMethod",
                List.of(idsParam, userIdsParam),
                List.<ParamInfo>of(idsParam, userIdsParam)
        );
        final var methodBuilder = methodBuilder();

        resolver.buildCollectionSizes(methodBuilder, statementInfo.sql());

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
                }
                """);
    }

    @Test
    void shouldBuildCollectionSizesWithoutCollectionParams() {
        final var resolver = new SimpleParamResolver(
                "testMethod",
                List.of(),
                List.of()
        );
        final var methodBuilder = methodBuilder();

        resolver.buildCollectionSizes(methodBuilder, List.of("DELETE FROM users"));

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var preStatement = new java.lang.StringBuilder("DELETE FROM users");
                }
                """);
    }

    private static SimpleParamResolver resolver(final List<SimpleParamInfo> params) {
        return new SimpleParamResolver("testMethod", params, List.of());
    }

    private SimpleParamInfo simpleParam(final String name,
                                        final String queryParamName,
                                        final String convertMethod,
                                        final TypeMirror type,
                                        final TypeMirror containerType,
                                        final boolean customEnum,
                                        final TypeMirror enumMethodType) {
        return SimpleParamInfo.builder()
                .withName(name)
                .withType(type)
                .withCustomEnum(customEnum)
                .withContainerType(containerType)
                .withQueryParamName(queryParamName)
                .withConvertMethod(convertMethod)
                .withAnnotations(List.of())
                .withIgnore(false)
                .withEnumMethodType(enumMethodType)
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

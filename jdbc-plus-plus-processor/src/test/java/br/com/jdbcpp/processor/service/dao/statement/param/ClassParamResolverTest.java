package br.com.jdbcpp.processor.service.dao.statement.param;

import br.com.jdbcpp.processor.dto.parameter.ClassParamInfo;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/statement/param/ClassParamResolverTest.txt",
        packageName = "com.example"
)
class ClassParamResolverTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldResolveNestedParamPath() {
        final var root = classParam("dto", "dto");
        final var middle = classParam("address", "address");
        final var leaf = simpleParam(
                "id",
                "id",
                "id",
                type(Long.class),
                null
        );
        final var resolver = new ClassParamResolver(
                "updateUser",
                Map.of("dtoAddressId", List.of(root, middle, leaf)),
                List.of()
        );

        assertThat(resolver.resolveParamPath("id")).isEqualTo("dto.address().id()");
        assertThat(resolver.getParamInfo("id")).isSameAs(leaf);
    }

    @Test
    void shouldResolveParamWhenMapKeyMatchesQueryParamName() {
        final var root = classParam("dto", "dto");
        final var leaf = simpleParam(
                "id",
                "differentQueryName",
                "id",
                type(Long.class),
                null
        );
        final var resolver = new ClassParamResolver(
                "updateUser",
                Map.of("legacy", List.of(root, leaf)),
                List.of()
        );

        assertThat(resolver.resolveParamPath("legacy")).isEqualTo("dto.id()");
        assertThat(resolver.getParamInfo("legacy")).isSameAs(leaf);
    }

    @Test
    void shouldRejectUnknownParam() {
        final var resolver = new ClassParamResolver(
                "updateCustomer",
                Map.of(),
                List.of()
        );

        assertThatThrownBy(() -> resolver.resolveParamPath("missing"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Param missing not found in method updateCustomer");
    }

    @Test
    void shouldBuildCollectionSizesForListAndArrayContainers() {
        final var longType = type(Long.class);
        final var idsParam = simpleParam(
                "ids",
                "ids",
                "getIds",
                parameterizedType(List.class, longType),
                longType
        );
        final var codesParam = simpleParam(
                "codes",
                "codes",
                "getCodes",
                processingEnv.getTypeUtils().getArrayType(longType),
                processingEnv.getTypeUtils().getArrayType(longType)
        );
        final var resolver = new ClassParamResolver(
                "updateUser",
                Map.of(),
                List.of(idsParam, codesParam)
        );
        final var statementInfo = StatementInfoFactory.create(
                "DELETE FROM users WHERE id IN :ids++: AND code IN :codes++:"
        );
        final var methodBuilder = methodBuilder();

        resolver.buildCollectionSizes(methodBuilder, statementInfo.sql());

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var idssize = ids.size();
                  final var codessize = codes.length;
                  final var preStatement = new java.lang.StringBuilder("DELETE FROM users WHERE id IN ");
                  preStatement.append("(?");
                  if (idssize > 1) {
                    preStatement.append(", ?".repeat(idssize - 1));
                  }
                  preStatement.append(")");
                  preStatement.append(" AND code IN ");
                  preStatement.append("(?");
                  if (codessize > 1) {
                    preStatement.append(", ?".repeat(codessize - 1));
                  }
                  preStatement.append(")");
                  preStatement.append("");
                }
                """);
    }

    @Test
    void shouldRejectCollectionParamWithoutContainerType() {
        final var idsParam = simpleParam(
                "ids",
                "ids",
                "getIds",
                type(Object.class),
                null
        );
        final var resolver = new ClassParamResolver(
                "updateUser",
                Map.of(),
                List.<ParamInfo>of(idsParam)
        );

        assertThatThrownBy(() -> resolver.buildCollectionSizes(
                methodBuilder(),
                List.of("DELETE FROM users")
        ))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Container type is null");
    }

    private ClassParamInfo classParam(final String name, final String convertMethod) {
        return ClassParamInfo.builder()
                .withName(name)
                .withType(type(Object.class))
                .withNestedProperties(List.of())
                .withRecordClass(false)
                .withConvertMethod(convertMethod)
                .withAnnotations(List.of())
                .build();
    }

    private SimpleParamInfo simpleParam(final String name,
                                        final String queryParamName,
                                        final String convertMethod,
                                        final TypeMirror type,
                                        final TypeMirror containerType) {
        return SimpleParamInfo.builder()
                .withName(name)
                .withType(type)
                .withCustomEnum(false)
                .withContainerType(containerType)
                .withQueryParamName(queryParamName)
                .withConvertMethod(convertMethod)
                .withAnnotations(List.of())
                .withIgnore(false)
                .withEnumMethodType(null)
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

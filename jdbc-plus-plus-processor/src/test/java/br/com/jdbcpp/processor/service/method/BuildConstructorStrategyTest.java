package br.com.jdbcpp.processor.service.method;

import br.com.jdbcpp.processor.dto.ParamKind;
import br.com.jdbcpp.processor.dto.result.ConstructorStrategy;
import br.com.jdbcpp.processor.exception.InvalidSelectResultMappingException;
import br.com.jdbcpp.processor.util.CollectionUtil;
import br.com.jdbcpp.processor.util.TypeUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.FieldSource;
import util.extension.Fixture;
import util.extension.MicroProcessorExtension;
import util.extension.ProcessingEnv;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.TypeElement;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/method/BuildConstructorStrategyTest.txt",
        packageName = "com.example"
)
class BuildConstructorStrategyTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldGenerateStrategyInfoForValidConstructor() throws Exception {
        final var typeElement = getTypeElement("UserWithConstructor");
        final var strategy = buildConstructorStrategyInstance();

        final var result = strategy.generateStrategyInfo(typeElement.asType(), "testMethod");

        assertThat(result).hasSize(2);
        assertThat(result.getFirst()).isInstanceOf(ConstructorStrategy.class);
        assertThat(result.getFirst().getName()).isEqualTo("id");
        assertThat(result.getFirst().getParamKind()).isEqualTo(ParamKind.JAVA_TYPE);
        assertThat(result.getFirst().getGenericType()).isNull();
        assertThat(result.getFirst().getResultSetIndex()).isOne();
        assertThat(result.get(1).getName()).isEqualTo("name");
        assertThat(result.get(1).getParamKind()).isEqualTo(ParamKind.JAVA_TYPE);
        assertThat(result.get(1).getGenericType()).isNull();
        assertThat(result.get(1).getResultSetIndex()).isEqualTo(2);
    }

    @Test
    void shouldReadCustomTypeFromPropStrategyOnConstructorParameter() throws Exception {
        final var typeElement = getTypeElement("UserWithCustomType");
        final var strategy = buildConstructorStrategyInstance();

        final var result = strategy.generateStrategyInfo(typeElement.asType(), "testMethod");

        assertThat(result).hasSize(2);
        assertThat(result.getFirst()).isInstanceOf(ConstructorStrategy.class);
        assertThat(((ConstructorStrategy) result.getFirst()).getCustomReturnType()).isEqualTo("java.lang.String");
        assertThat(((ConstructorStrategy) result.get(1)).getCustomReturnType()).isNull();
    }

    private static final List<Arguments> shouldThrowExceptionWhenUsingInvalidClassConfiguration =
            List.of(
                    Arguments.of("UserWithNoParamConstructor", List.of("UserWithNoParamConstructor", "must have a public constructor with parameters")),
                    Arguments.of("UserWithMultipleConstructors", List.of("testMethod", "UserWithMultipleConstructors", "must have only one constructor"))
            );

    @ParameterizedTest
    @FieldSource
    void shouldThrowExceptionWhenUsingInvalidClassConfiguration(final String typeElementName,
                                                                final List<String> messageFragments) {
        final var typeElement = getTypeElement(typeElementName);
        final var strategy = buildConstructorStrategyInstance();

        final var exceptionAssert =
                assertThatThrownBy(() -> strategy.generateStrategyInfo(typeElement.asType(), "testMethod"))
                .isInstanceOf(InvalidSelectResultMappingException.class);

        messageFragments.forEach(exceptionAssert::hasMessageContaining);
    }

    @Test
    void shouldDetermineParamKindAsNestedObject() throws Exception {
        final var typeElement = getTypeElement("UserWithMixedTypes");
        final var strategy = buildConstructorStrategyInstance();

        final var result = strategy.generateStrategyInfo(typeElement.asType(), "testMethod");

        assertThat(result).hasSize(5);
        assertThat(result.get(2).getParamKind()).isEqualTo(ParamKind.NESTED_OBJECT);
        assertThat(result.get(2).getGenericType()).isNull();
    }

    @Test
    void shouldDetermineParamKindAsCollectionJavaType() throws Exception {
        final var typeElement = getTypeElement("UserWithMixedTypes");
        final var strategy = buildConstructorStrategyInstance();

        final var result = strategy.generateStrategyInfo(typeElement.asType(), "testMethod");

        assertThat(result).hasSize(5);
        assertThat(result.get(3).getParamKind()).isEqualTo(ParamKind.COLLECTION_JAVA_TYPE);
        assertThat(result.get(3).getGenericType()).isNotNull().hasToString("java.lang.String");
    }

    @Test
    void shouldDetermineParamKindAsCollectionNested() throws Exception {
        final var typeElement = getTypeElement("UserWithMixedTypes");
        final var strategy = buildConstructorStrategyInstance();

        final var result = strategy.generateStrategyInfo(typeElement.asType(), "testMethod");

        assertThat(result).hasSize(5);
        assertThat(result.get(4).getParamKind()).isEqualTo(ParamKind.COLLECTION_NESTED);
        assertThat(result.get(4).getGenericType())
                .isNotNull()
                .hasToString("com.example.BuildConstructorStrategyTest.Address");
    }

    private TypeElement getTypeElement(final String className) {
        return processingEnv.getElementUtils()
                .getTypeElement("com.example.BuildConstructorStrategyTest." + className);
    }

    private BuildConstructorStrategy buildConstructorStrategyInstance() {
        final var collectionUtil = new CollectionUtil(processingEnv.getTypeUtils());
        final var typeUtil = new TypeUtil(
                processingEnv.getElementUtils(),
                processingEnv.getTypeUtils(),
                collectionUtil
        );
        return new BuildConstructorStrategy(
                processingEnv.getTypeUtils(),
                typeUtil,
                collectionUtil
        );
    }

}

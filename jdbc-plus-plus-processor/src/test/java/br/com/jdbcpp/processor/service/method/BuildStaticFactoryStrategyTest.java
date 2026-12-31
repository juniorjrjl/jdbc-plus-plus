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
        resourcePath = "service/method/BuildStaticFactoryStrategyTest.txt",
        packageName = "com.example"
)
class BuildStaticFactoryStrategyTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldGenerateStrategyInfoForValidStaticFactory() throws Exception {
        final var typeElement = getTypeElement("UserWithValidFactory");
        final var strategy = buildStaticFactoryStrategyInstance();

        final var result = strategy.generateStrategyInfo(typeElement.asType(), "from", "testMethod");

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
    void shouldReadCustomTypeFromPropStrategyOnFactoryParameter() throws Exception {
        final var typeElement = getTypeElement("UserWithCustomType");
        final var strategy = buildStaticFactoryStrategyInstance();

        final var result = strategy.generateStrategyInfo(typeElement.asType(), "from", "testMethod");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst()).isInstanceOf(ConstructorStrategy.class);
        assertThat(((ConstructorStrategy) result.getFirst()).getCustomReturnType()).isEqualTo("java.lang.String");
    }

    private static final List<Arguments> shouldThrowExceptionWhenUsingInvalidClassConfiguration =
            List.of(
                    Arguments.of("UserWithNoFactory", List.of(
                            "testMethod",
                            "UserWithNoFactory",
                            "must have a public static factory method named from"
                    )),
                    Arguments.of("UserWithMultipleFactories", List.of(
                            "testMethod",
                            "UserWithMultipleFactories",
                            "must have only one static factory method named from"
                    )),
                    Arguments.of("UserWithNonPublicFactory", List.of(
                            "testMethod",
                            "from",
                            "UserWithNonPublicFactory",
                            "must be public static"
                    )),
                    Arguments.of("UserWithNonStaticFactory", List.of(
                            "testMethod",
                            "from",
                            "UserWithNonStaticFactory",
                            "must be public static"
                    )),
                    Arguments.of("UserWithWrongReturnType", List.of(
                            "testMethod",
                            "from",
                            "UserWithWrongReturnType",
                            "must return"
                    )),
                    Arguments.of("UserWithNoParameters", List.of(
                            "testMethod",
                            "from",
                            "UserWithNoParameters",
                            "must have at least one parameter"
                    ))
            );

    @ParameterizedTest
    @FieldSource
    void shouldThrowExceptionWhenUsingInvalidClassConfiguration(final String typeElementName,
                                                                final List<String> messageFragments) {
        final var typeElement = getTypeElement(typeElementName);
        final var strategy = buildStaticFactoryStrategyInstance();

        final var exceptionAssert =
                assertThatThrownBy(() -> strategy.generateStrategyInfo(typeElement.asType(), "from", "testMethod"))
                        .isInstanceOf(InvalidSelectResultMappingException.class);

        messageFragments.forEach(exceptionAssert::hasMessageContaining);
    }

    @Test
    void shouldDetermineParamKindsForFactoryParameters() throws Exception {
        final var typeElement = getTypeElement("UserWithMixedTypes");
        final var strategy = buildStaticFactoryStrategyInstance();

        final var result = strategy.generateStrategyInfo(typeElement.asType(), "from", "testMethod");

        assertThat(result).hasSize(5);
        assertThat(result.get(2).getParamKind()).isEqualTo(ParamKind.NESTED_OBJECT);
        assertThat(result.get(3).getParamKind()).isEqualTo(ParamKind.COLLECTION_JAVA_TYPE);
        assertThat(result.get(3).getGenericType()).isNotNull().hasToString("java.lang.String");
        assertThat(result.get(4).getParamKind()).isEqualTo(ParamKind.COLLECTION_NESTED);
        assertThat(result.get(4).getGenericType())
                .isNotNull()
                .hasToString("com.example.BuildStaticFactoryStrategyTest.Address");
    }

    private TypeElement getTypeElement(final String className) {
        return processingEnv.getElementUtils()
                .getTypeElement("com.example.BuildStaticFactoryStrategyTest." + className);
    }

    private BuildStaticFactoryStrategy buildStaticFactoryStrategyInstance() {
        final var collectionUtil = new CollectionUtil(processingEnv.getTypeUtils());
        final var typeUtil = new TypeUtil(
                processingEnv.getElementUtils(),
                processingEnv.getTypeUtils(),
                collectionUtil
        );
        final var buildConstructorStrategy = new BuildConstructorStrategy(
                processingEnv.getTypeUtils(),
                typeUtil,
                collectionUtil
        );
        return new BuildStaticFactoryStrategy(
                processingEnv.getTypeUtils(),
                buildConstructorStrategy
        );
    }

}

package br.com.jdbcpp.processor.service.method;

import br.com.jdbcpp.processor.dto.ParamKind;
import br.com.jdbcpp.processor.dto.result.BuilderStrategyInfo;
import br.com.jdbcpp.processor.dto.result.SetterStrategy;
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
        resourcePath = "service/method/BuildBuilderStrategyTest.txt",
        packageName = "com.example"
)
class BuildBuilderStrategyTest {

    private static final BuilderStrategyInfo DEFAULT_INFO =
            new BuilderStrategyInfo("builder", "", "", "build");

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldGenerateStrategyInfoForLombokShapedBuilderWithoutAnnotations() throws Exception {
        final var target = resolve("User", DEFAULT_INFO);

        assertThat(target.info().factoryHasTypeParameters()).isFalse();
        assertThat(target.strategies()).hasSize(2);

        final var id = strategy(target, 0);
        assertThat(id.getName()).isEqualTo("id");
        assertThat(id.getMethodName()).isEqualTo("id");
        assertThat(id.getType()).hasToString("java.lang.Long");
        assertThat(id.getParamKind()).isEqualTo(ParamKind.JAVA_TYPE);
        assertThat(id.getResultSetIndex()).isNull();

        final var name = strategy(target, 1);
        assertThat(name.getName()).isEqualTo("name");
        assertThat(name.getMethodName()).isEqualTo("name");
        assertThat(name.getType()).hasToString("java.lang.String");
    }

    @Test
    void shouldApplyCustomFactoryPrefixSuffixAndTerminalMethod() throws Exception {
        final var target = resolve(
                "CustomTarget",
                new BuilderStrategyInfo("createBuilder", "with", "Value", "create")
        );

        assertThat(target.strategies()).hasSize(2);
        final var id = (SetterStrategy) target.strategies().get(0);
        final var name = (SetterStrategy) target.strategies().get(1);
        assertThat(id.getMethodName()).isEqualTo("withIdValue");
        assertThat(name.getMethodName()).isEqualTo("withNameValue");
    }

    @Test
    void shouldReusePropStrategyValueIgnoreTypeCustomizationAndIndexes() throws Exception {
        final var target = resolve("AnnotatedTarget", DEFAULT_INFO);

        assertThat(target.strategies()).hasSize(2);
        final var id = strategy(target, 0);
        assertThat(id.getName()).isEqualTo("id");
        assertThat(id.getMethodName()).isEqualTo("changeId");
        assertThat(id.getResultSetIndex()).isNull();

        final var name = strategy(target, 1);
        assertThat(name.getName()).isEqualTo("name");
        assertThat(name.getMethodName()).isEqualTo("name");
        assertThat(name.getCustomReturnType()).isEqualTo("java.lang.String");
    }

    @Test
    void shouldUseIndexBasedAccessWhenEveryMappedPropertyHasContiguousIndex() throws Exception {
        final var target = resolve("IndexedTarget", DEFAULT_INFO);

        assertThat(target.strategies()).hasSize(2);
        assertThat(strategy(target, 0).getResultSetIndex()).isEqualTo(2);
        assertThat(strategy(target, 1).getResultSetIndex()).isOne();
    }

    @Test
    void shouldFallBackToNameAccessWhenIndexConfigurationIsPartial() throws Exception {
        final var target = resolve("PartialIndexedTarget", DEFAULT_INFO);

        assertThat(target.strategies()).hasSize(2);
        assertThat(strategy(target, 0).getResultSetIndex()).isNull();
        assertThat(strategy(target, 1).getResultSetIndex()).isNull();
    }

    @Test
    void shouldAllowBoxedBuilderParameterForPrimitiveField() throws Exception {
        final var target = resolve("PrimitiveTarget", DEFAULT_INFO);

        assertThat(target.strategies()).hasSize(1);
        assertThat(strategy(target, 0).getType()).hasToString("long");
        assertThat(strategy(target, 0).getMethodName()).isEqualTo("id");
    }

    @Test
    void shouldIgnoreStaticFields() throws Exception {
        final var target = resolve("StaticFieldTarget", DEFAULT_INFO);

        assertThat(target.strategies()).hasSize(1);
        assertThat(strategy(target, 0).getName()).isEqualTo("id");
    }

    @Test
    void shouldGenerateEmptyStrategiesWhenAllFieldsAreIgnored() throws Exception {
        final var target = resolve("AllIgnoredTarget", DEFAULT_INFO);

        assertThat(target.strategies()).isEmpty();
    }

    @Test
    void shouldDetectCollectionBuilderFieldType() throws Exception {
        final var target = resolve("CollectionTarget", DEFAULT_INFO);

        assertThat(target.strategies()).hasSize(1);
        final var tags = strategy(target, 0);
        assertThat(tags.getName()).isEqualTo("tags");
        assertThat(tags.getType()).hasToString("java.util.List<java.lang.String>");
        assertThat(tags.getParamKind()).isEqualTo(ParamKind.COLLECTION_JAVA_TYPE);
        assertThat(tags.getGenericType()).hasToString("java.lang.String");
    }

    @Test
    void shouldResolveNullableAnnotatedBuilderField() throws Exception {
        final var target = resolve("NullableFieldTarget", DEFAULT_INFO);

        assertThat(target.strategies()).hasSize(1);
        final var name = strategy(target, 0);
        assertThat(name.getName()).isEqualTo("name");
        assertThat(name.getMethodName()).isEqualTo("name");
        assertThat(name.getType()).hasToString("java.lang.String");
    }

    @Test
    void shouldResolveRecordFieldsWithExplicitBuilder() throws Exception {
        final var target = resolve("RecordTarget", DEFAULT_INFO);

        assertThat(target.strategies()).hasSize(2);
        assertThat(strategy(target, 0).getName()).isEqualTo("id");
        assertThat(strategy(target, 1).getName()).isEqualTo("name");
    }

    @Test
    void shouldResolveGenericTargetAndBuilderTypeArguments() throws Exception {
        final var boxElement = getTypeElement("Box");
        final var stringType = processingEnv.getElementUtils()
                .getTypeElement("java.lang.String")
                .asType();
        final var boxString = processingEnv.getTypeUtils()
                .getDeclaredType(boxElement, stringType);

        final var target = buildBuilderStrategy().resolve(boxString, DEFAULT_INFO, "findBox");

        assertThat(target.info().factoryHasTypeParameters()).isTrue();
        assertThat(target.strategies()).hasSize(1);
        final var value = strategy(target, 0);
        assertThat(value.getName()).isEqualTo("value");
        assertThat(value.getMethodName()).isEqualTo("value");
        assertThat(value.getType()).hasToString("java.lang.String");
        assertThat(value.getResultSetIndex()).isEqualTo(1);
    }

    @Test
    void shouldIgnorePropStrategyAnnotationsDeclaredOnTargetFields() throws Exception {
        final var target = resolve("DtoAnnotationIgnoredTarget", DEFAULT_INFO);

        assertThat(target.strategies()).hasSize(1);
        final var id = strategy(target, 0);
        assertThat(id.getName()).isEqualTo("id");
        assertThat(id.getMethodName()).isEqualTo("id");
        assertThat(id.getResultSetIndex()).isNull();
        assertThat(id.getCustomReturnType()).isNull();
    }

    @Test
    void shouldMapBuilderFieldWithoutCorrespondingTargetField() throws Exception {
        final var target = resolve("BuilderOnlyFieldTarget", DEFAULT_INFO);

        assertThat(target.strategies()).hasSize(1);
        final var extra = strategy(target, 0);
        assertThat(extra.getName()).isEqualTo("extra");
        assertThat(extra.getMethodName()).isEqualTo("extra");
        assertThat(extra.getResultSetIndex()).isEqualTo(1);
    }

    @Test
    void shouldRejectGenericTargetWithWildcardTypeArgument() {
        final var boxElement = getTypeElement("Box");
        final var wildcard = processingEnv.getTypeUtils().getWildcardType(null, null);
        final var boxWildcard = processingEnv.getTypeUtils().getDeclaredType(boxElement, wildcard);

        assertThatThrownBy(() -> buildBuilderStrategy().resolve(boxWildcard, DEFAULT_INFO, "findBox"))
                .isInstanceOf(InvalidSelectResultMappingException.class)
                .hasMessageContaining("findBox")
                .hasMessageContaining("must not contain unresolved type variables or wildcards");
    }

    @Test
    void shouldRejectBuilderWithoutFields() {
        assertInvalidConfiguration("NoFieldsTarget", "no fields found in builder");
    }

    @Test
    void shouldRejectGapInSequentialResultSetIndexes() {
        assertInvalidConfiguration("GapIndexedTarget", "not using sequential numbers");
    }

    @Test
    void shouldRejectResultSetIndexesNotStartingAtOne() {
        assertInvalidConfiguration("MinIndexedTarget", "minimum result set index of 1");
    }

    private static final List<Arguments> invalidConfigurations = List.of(
            Arguments.of("MissingFactoryTarget", List.of(
                    "testMethod",
                    "MissingFactoryTarget",
                    "must have a public static builder factory method named builder"
            )),
            Arguments.of("MultipleFactoriesTarget", List.of(
                    "testMethod",
                    "MultipleFactoriesTarget",
                    "must have only one builder factory method named builder"
            )),
            Arguments.of("NonPublicFactoryOnlyTarget", List.of(
                    "testMethod",
                    "builder",
                    "must be public static and non-abstract"
            )),
            Arguments.of("NonStaticFactoryTarget", List.of(
                    "testMethod",
                    "builder",
                    "must be public static and non-abstract"
            )),
            Arguments.of("ParameterizedFactoryTarget", List.of(
                    "testMethod",
                    "builder",
                    "must have no parameters"
            )),
            Arguments.of("NonPublicBuilderTarget", List.of(
                    "testMethod",
                    "PackagePrivateBuilder",
                    "must be public"
            )),
            Arguments.of("MissingTerminalTarget", List.of(
                    "testMethod",
                    "MissingTerminalTarget",
                    "must have a public instance terminal method named build with no parameters"
            )),
            Arguments.of("ParameterizedTerminalTarget", List.of(
                    "testMethod",
                    "ParameterizedTerminalTarget",
                    "must have a public instance terminal method named build with no parameters"
            )),
            Arguments.of("WrongTerminalReturnTarget", List.of(
                    "testMethod",
                    "build",
                    "must return",
                    "WrongTerminalReturnTarget"
            )),
            Arguments.of("NonFluentSetterTarget", List.of(
                    "testMethod",
                    "id",
                    "must be a public fluent instance method with one parameter"
            )),
            Arguments.of("MissingSetterTarget", List.of(
                    "testMethod",
                    "property 'id'",
                    "expected method 'id'"
            )),
            Arguments.of("IncompatibleSetterTarget", List.of(
                    "testMethod",
                    "id",
                    "must be a public fluent instance method with one parameter compatible with property 'id'"
            )),
            Arguments.of("AmbiguousSetterTarget", List.of(
                    "testMethod",
                    "id",
                    "is ambiguous: multiple compatible overloads exist"
            ))
    );

    @ParameterizedTest
    @FieldSource("invalidConfigurations")
    void shouldRejectInvalidBuilderConfiguration(final String targetName,
                                                 final List<String> messageFragments) {
        final var target = getTypeElement(targetName);

        final var exceptionAssert = assertThatThrownBy(() ->
                buildBuilderStrategy().resolve(target.asType(), DEFAULT_INFO, "testMethod"))
                .isInstanceOf(InvalidSelectResultMappingException.class);

        messageFragments.forEach(exceptionAssert::hasMessageContaining);
    }

    private void assertInvalidConfiguration(final String targetName, final String message) {
        final var target = getTypeElement(targetName);

        assertThatThrownBy(() -> buildBuilderStrategy().resolve(target.asType(), DEFAULT_INFO, "testMethod"))
                .isInstanceOf(InvalidSelectResultMappingException.class)
                .hasMessageContaining(message);
    }

    private BuildBuilderStrategy.BuilderResolution resolve(final String targetName,
                                                           final BuilderStrategyInfo info) throws Exception {
        final var target = getTypeElement(targetName);
        return buildBuilderStrategy().resolve(target.asType(), info, "testMethod");
    }

    private static SetterStrategy strategy(final BuildBuilderStrategy.BuilderResolution resolution,
                                           final int index) {
        return (SetterStrategy) resolution.strategies().get(index);
    }

    private TypeElement getTypeElement(final String className) {
        return processingEnv.getElementUtils()
                .getTypeElement("com.example.BuildBuilderStrategyTest." + className);
    }

    private BuildBuilderStrategy buildBuilderStrategy() {
        final var types = processingEnv.getTypeUtils();
        final var elements = processingEnv.getElementUtils();
        final var collectionUtil = new CollectionUtil(types);
        final var typeUtil = new TypeUtil(elements, types, collectionUtil);
        return new BuildBuilderStrategy(types, elements, typeUtil, collectionUtil);
    }

}

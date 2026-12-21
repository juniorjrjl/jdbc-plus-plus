package br.com.jdbcpp.processor.service.validation;

import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.exception.InvalidMethodSignatureException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import util.extension.Fixture;
import util.extension.FixtureElement;
import util.extension.MicroProcessorExtension;
import util.extension.ProcessingEnv;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.ElementFilter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/validation/CustomizationValidatorTest.txt",
        packageName = "com.example"
)
class CustomizationValidatorTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;
    @FixtureElement
    private TypeElement fixture;

    @Test
    void shouldIgnoreMethodWithoutFullColumnMap() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.InterfaceDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();

        assertThatCode(() -> validator.validateFullColumnMap(method, dao, expectedType, null))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                new OperationCustomize(null, null, null, List.of(), List.of())
        )).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "mapUser",
            "mapAdmin",
            "mapRuntimeException",
            "mapError"
    })
    void shouldAcceptValidInterfaceMapper(final String mapperName) {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.InterfaceDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();

        assertThatCode(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize(mapperName)
        )).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"mapPublic", "mapProtected", "mapPackagePrivate"})
    void shouldAcceptValidAbstractClassMapper(final String mapperName) {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.AbstractClassDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();

        assertThatCode(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize(mapperName)
        )).doesNotThrowAnyException();
    }

    @Test
    void shouldAcceptInheritedDefaultMapper() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.ChildDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();

        assertThatCode(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize("mapInherited")
        )).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectBlankMapperName() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.InterfaceDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();

        assertThatThrownBy(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize(" ")
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("non-blank mapper method name");
    }

    @ParameterizedTest
    @ValueSource(strings = {"missingMapper", "mapWrongParams", "mapWrongParamType"})
    void shouldRejectUnresolvedMapper(final String mapperName) {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.InterfaceDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();

        assertThatThrownBy(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize(mapperName)
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("was found in");
    }

    @ParameterizedTest
    @ValueSource(strings = {"mapStatic", "mapPrivate", "mapAbstract"})
    void shouldRejectInterfaceMapperWithUnsupportedModifier(final String mapperName) {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.InterfaceDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();

        assertThatThrownBy(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize(mapperName)
        )).isInstanceOf(InvalidMethodSignatureException.class);
    }

    @Test
    void shouldRejectAbstractClassMapperWithUnsupportedModifier() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.AbstractClassDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();

        assertThatThrownBy(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize("mapPrivate")
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("must not be private");

        assertThatThrownBy(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize("mapStatic")
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("must be an instance method");

        assertThatThrownBy(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize("mapAbstract")
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("must be a concrete method");
    }

    @ParameterizedTest
    @ValueSource(strings = {"mapCheckedException", "mapIOException"})
    void shouldRejectUnsupportedCheckedException(final String mapperName) {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.InterfaceDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();

        assertThatThrownBy(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize(mapperName)
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("unsupported checked exception");
    }

    @ParameterizedTest
    @ValueSource(strings = {"mapVoid", "mapPrimitiveInt", "mapInteger", "mapObject"})
    void shouldRejectIncompatibleReturnType(final String mapperName) {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.InterfaceDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();

        assertThatThrownBy(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize(mapperName)
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("not assignable");
    }

    @Test
    void shouldAllowPrimitiveMapperForBoxedResultType() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.InterfaceDao");
        final var method = method(dao, "find");
        final var expectedType = type("java.lang.Integer").asType();

        assertThatCode(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                customize("mapPrimitiveInt")
        )).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectColumnMapRangeConflict() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.InterfaceDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                "mapUser",
                List.of(),
                List.of(new ColumnMapRangeInfo("map", 1, 2))
        );

        assertThatThrownBy(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                operationCustomize
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("@ColumnMapRange");
    }

    @Test
    void shouldRejectResultSetMapConflict() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.InterfaceDao");
        final var method = method(dao, "find");
        final var expectedType = type("com.example.CustomizationValidatorTest.User").asType();
        final var operationCustomize = new OperationCustomize(
                null,
                "mapResultSet",
                "mapUser",
                List.of(),
                List.of()
        );

        assertThatThrownBy(() -> validator.validateFullColumnMap(
                method,
                dao,
                expectedType,
                operationCustomize
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("@ResultSetMap");
    }

    private CustomizationValidator createValidator() {
        final var elements = processingEnv.getElementUtils();
        final var types = processingEnv.getTypeUtils();
        return new CustomizationValidator(
                elements,
                types,
                elements.getTypeElement("java.sql.ResultSet").asType(),
                elements.getTypeElement("java.sql.SQLException").asType(),
                elements.getTypeElement("java.lang.RuntimeException").asType(),
                elements.getTypeElement("java.lang.Error").asType()
        );
    }

    private TypeElement type(final String canonicalName) {
        return processingEnv.getElementUtils().getTypeElement(canonicalName);
    }

    private ExecutableElement method(final TypeElement type, final String methodName) {
        return ElementFilter.methodsIn(type.getEnclosedElements()).stream()
                .filter(m -> m.getSimpleName().toString().equals(methodName))
                .findFirst()
                .orElseThrow();
    }

    private OperationCustomize customize(final String mapperName) {
        return new OperationCustomize(null, null, mapperName, List.of(), List.of());
    }

}

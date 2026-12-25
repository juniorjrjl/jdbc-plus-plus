package br.com.jdbcpp.processor.service.validation;

import br.com.jdbcpp.api.method.read.Query;
import br.com.jdbcpp.api.method.write.Command;
import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.InputMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.exception.InvalidMethodSignatureException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

import static java.util.Objects.requireNonNull;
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

    @ParameterizedTest
    @ValueSource(strings = {
            "find",
            "findAll",
            "findOverloaded",
            "findTyped",
            "findWithRuntimeException",
            "findWithError"
    })
    void shouldAcceptValidInterfaceStatementFactory(final String methodName) {
        assertQueryFactoryAccepted("StatementFactoryInterfaceDao", methodName);
    }

    @ParameterizedTest
    @ValueSource(strings = {"buildPublic", "buildProtected", "buildPackagePrivate"})
    void shouldAcceptAccessibleAbstractClassStatementFactory(final String factoryName) {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.StatementFactoryAbstractClassDao");
        final var method = method(dao, "find");

        assertThatCode(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Query",
                "",
                factoryName,
                null
        )).doesNotThrowAnyException();
    }

    @Test
    void shouldAcceptInheritedDefaultStatementFactory() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.ChildStatementFactoryDao");
        final var method = method(dao, "find");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        assertThatCode(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Query",
                query.value(),
                query.statementFactory(),
                null
        )).doesNotThrowAnyException();
    }

    @Test
    void shouldAcceptInheritedAbstractClassStatementFactory() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.ChildStatementFactoryAbstractDao");
        final var method = method(dao, "find");

        assertThatCode(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Query",
                "",
                "buildInherited",
                null
        )).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"update", "deleteAll"})
    void shouldAcceptCommandStatementFactory(final String methodName) {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.StatementFactoryCommandDao");
        final var method = method(dao, methodName);
        final var command = requireNonNull(method.getAnnotation(Command.class));

        assertThatCode(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Command",
                command.value(),
                command.statementFactory(),
                null
        )).doesNotThrowAnyException();
    }

    @Test
    void shouldIgnoreAbsentStatementFactory() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.StatementFactoryInterfaceDao");
        final var method = method(dao, "find");

        assertThatCode(() -> {
            validator.validateStatementFactory(method, dao, "@Query", "", "   ", null);
            validator.validateStatementFactory(method, dao, "@Query", "SELECT * FROM users", "", null);
            validator.validateStatementFactory(method, dao, "@Query", "", "", null);
        }).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectStaticSqlAndStatementFactoryCombination() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.StatementFactoryInterfaceDao");
        final var method = method(dao, "find");

        assertThatThrownBy(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Query",
                "SELECT * FROM users",
                "buildUser",
                null
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("cannot declare both")
                .hasMessageContaining("@Query")
                .hasMessageContaining("statementFactory");
    }

    @Test
    void shouldRejectStaticCommandAndStatementFactoryCombination() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.StatementFactoryCommandDao");
        final var method = method(dao, "update");

        assertThatThrownBy(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Command",
                "UPDATE users SET name = :name:",
                "buildUpdate",
                null
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("cannot declare both")
                .hasMessageContaining("@Command")
                .hasMessageContaining("statementFactory");
    }

    @Test
    void shouldRejectStatementFactoryWithInputMap() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.StatementFactoryInterfaceDao");
        final var method = method(dao, "find");
        final var operationCustomize = new OperationCustomize(
                "mapInput",
                null,
                null,
                List.of(),
                List.of()
        );

        assertThatThrownBy(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Query",
                "",
                "buildUser",
                operationCustomize
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("@InputMap");
    }

    @Test
    void shouldRejectStatementFactoryWithInputMapRange() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.StatementFactoryInterfaceDao");
        final var method = method(dao, "find");
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                null,
                List.of(new InputMapRangeInfo("range", 1, 2)),
                List.of()
        );

        assertThatThrownBy(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Query",
                "",
                "buildUser",
                operationCustomize
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("@InputMapRange");
    }

    @Test
    void shouldAllowResultMappingCustomizationWithStatementFactory() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.StatementFactoryInterfaceDao");
        final var method = method(dao, "find");
        final var operationCustomize = new OperationCustomize(
                null,
                "mapResultSet",
                null,
                List.of(),
                List.of(new ColumnMapRangeInfo("map", 1, 2))
        );

        assertThatCode(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Query",
                "",
                "buildUser",
                operationCustomize
        )).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectMissingStatementFactory() {
        assertQueryFactoryRejected("findWithMissingFactory", "no method named missingFactory");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "findWithWrongParamCount",
            "findWithWrongParamType",
            "findWithWrongOrder",
            "findWithMissingConnection"
    })
    void shouldRejectStatementFactoryWithInvalidParameters(final String methodName) {
        assertQueryFactoryRejected(methodName, "no method build", "java.sql.Connection");
    }

    @ParameterizedTest
    @ValueSource(strings = {"findWithWrongReturn", "findWithVoidReturn", "findWithCallableReturn"})
    void shouldRejectStatementFactoryWithInvalidReturnType(final String methodName) {
        assertQueryFactoryRejected(methodName, "must be exactly java.sql.PreparedStatement");
    }

    @ParameterizedTest
    @CsvSource({
            "findWithStaticFactory, must be an instance method",
            "findWithPrivateFactory, must not be private",
            "findWithAbstractFactory, must be a concrete method"
    })
    void shouldRejectInterfaceStatementFactoryWithUnsupportedModifier(final String methodName,
                                                                      final String expectedMessage) {
        assertQueryFactoryRejected(methodName, expectedMessage);
    }

    @Test
    void shouldRejectAbstractClassStatementFactoryWithUnsupportedModifier() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.StatementFactoryAbstractClassDao");
        final var method = method(dao, "find");

        assertThatThrownBy(() -> validator.validateStatementFactory(
                method, dao, "@Query", "", "buildPrivate", null
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("must not be private");

        assertThatThrownBy(() -> validator.validateStatementFactory(
                method, dao, "@Query", "", "buildStatic", null
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("must be an instance method");

        assertThatThrownBy(() -> validator.validateStatementFactory(
                method, dao, "@Query", "", "buildAbstract", null
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("must be a concrete method");
    }

    @ParameterizedTest
    @ValueSource(strings = {"findWithCheckedException", "findWithIOException"})
    void shouldRejectStatementFactoryWithUnsupportedCheckedException(final String methodName) {
        assertQueryFactoryRejected(methodName, "unsupported checked exception");
    }

    @Test
    void shouldRejectAmbiguousStatementFactory() {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.AmbiguousStatementFactoryDao");
        final var method = method(dao, "find");

        assertThatThrownBy(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Query",
                "",
                "buildAmbiguous",
                null
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("ambiguous statement factory");
    }

    private void assertQueryFactoryAccepted(final String daoSimpleName, final String methodName) {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest." + daoSimpleName);
        final var method = method(dao, methodName);
        final var query = requireNonNull(method.getAnnotation(Query.class));

        assertThatCode(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Query",
                query.value(),
                query.statementFactory(),
                null
        )).doesNotThrowAnyException();
    }

    private void assertQueryFactoryRejected(final String methodName, final String... expectedMessages) {
        final var validator = createValidator();
        final var dao = type("com.example.CustomizationValidatorTest.StatementFactoryInterfaceDao");
        final var method = method(dao, methodName);
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var assertion = assertThatThrownBy(() -> validator.validateStatementFactory(
                method,
                dao,
                "@Query",
                query.value(),
                query.statementFactory(),
                null
        )).isInstanceOf(InvalidMethodSignatureException.class);

        for (final var expectedMessage : expectedMessages) {
            assertion.hasMessageContaining(expectedMessage);
        }
    }

    private CustomizationValidator createValidator() {
        final var elements = processingEnv.getElementUtils();
        final var types = processingEnv.getTypeUtils();
        return new CustomizationValidator(
                elements,
                types,
                elements.getTypeElement("java.sql.ResultSet").asType(),
                elements.getTypeElement("java.sql.Connection").asType(),
                elements.getTypeElement("java.sql.PreparedStatement").asType(),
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

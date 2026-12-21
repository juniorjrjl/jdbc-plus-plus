package br.com.jdbcpp.processor.service.validation;

import br.com.jdbcpp.api.method.write.CommandType;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import br.com.jdbcpp.processor.dto.statement.StatementParam;
import br.com.jdbcpp.processor.exception.InvalidInputParamException;
import br.com.jdbcpp.processor.exception.InvalidMethodSignatureException;
import br.com.jdbcpp.processor.exception.MoreParamsThanStatementNeedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import util.extension.Fixture;
import util.extension.FixtureElement;
import util.extension.MicroProcessorExtension;
import util.extension.ProcessingEnv;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.ElementFilter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/validation/MethodValidatorTest.txt",
        packageName = "com.example"
)
class MethodValidatorTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;
    @FixtureElement
    private TypeElement fixture;
    private MethodValidator createMethodValidator(){
        final var longType = processingEnv.getElementUtils()
                .getTypeElement("java.lang.Long").asType();
        final var integerType = processingEnv.getElementUtils()
                .getTypeElement("java.lang.Integer").asType();
        final var throwable = processingEnv.getElementUtils()
                .getTypeElement("java.lang.Throwable").asType();
        final var sqlException = processingEnv.getElementUtils()
                .getTypeElement("java.sql.SQLException").asType();
        return new MethodValidator(
                processingEnv.getTypeUtils(),
                longType,
                integerType,
                throwable,
                sqlException
        );
    }


    private static Stream<Arguments> shouldValidateReturnWhenRowsAffectedTrue() {
        return Stream.of(
                Arguments.of("methodReturningInt", CommandType.INSERT),
                Arguments.of("methodReturningInteger", CommandType.INSERT),
                Arguments.of("methodReturningLongWrapper", CommandType.INSERT),
                Arguments.of("methodReturningLong", CommandType.INSERT),

                Arguments.of("methodReturningInt", CommandType.UPDATE),
                Arguments.of("methodReturningInteger", CommandType.UPDATE),
                Arguments.of("methodReturningLongWrapper", CommandType.UPDATE),
                Arguments.of("methodReturningLong", CommandType.UPDATE),

                Arguments.of("methodReturningInt", CommandType.DELETE),
                Arguments.of("methodReturningInteger", CommandType.DELETE),
                Arguments.of("methodReturningLongWrapper", CommandType.DELETE),
                Arguments.of("methodReturningLong", CommandType.DELETE)
        );
    }

    @ParameterizedTest
    @MethodSource
    void shouldValidateReturnWhenRowsAffectedTrue(final String methodName,
                                                  final CommandType commandType) {
        final var methodValidator = createMethodValidator();
        final var method = getMethod(methodName);

        assertThatNoException().isThrownBy(() ->
                methodValidator.validateWriteReturn(
                        method,
                        null,
                        true,
                        commandType,
                        false
                ));
    }

    private static Stream<Arguments> shouldThrowExceptionWhenRowsAffectedTrueAndInvalidReturn() {
        return Stream.of(
                Arguments.of("methodReturningString", CommandType.INSERT),
                Arguments.of("methodReturningObject", CommandType.UPDATE),
                Arguments.of("methodReturningVoid", CommandType.DELETE)
        );
    }

    @ParameterizedTest
    @MethodSource
    void shouldThrowExceptionWhenRowsAffectedTrueAndInvalidReturn(final String methodName,
                                                                  final CommandType commandType) {
        final var methodValidator = createMethodValidator();
        final var method = getMethod(methodName);

        assertThatThrownBy(() -> methodValidator.validateWriteReturn(
                method,
                null,
                true,
                commandType,
                false
                ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("is defined to return rows affected, but return is not int or long");
    }

    private static Stream<Arguments> shouldValidateReturnWhenRowsAffectedFalse() {
        return Stream.of(
                Arguments.of("methodReturningVoid", CommandType.INSERT, false),
                Arguments.of("methodReturningStringWithClassParam", CommandType.INSERT, true),
                Arguments.of("methodReturningVoid", CommandType.UPDATE, false),
                Arguments.of("methodReturningStringWithClassParam", CommandType.UPDATE, true),
                Arguments.of("methodReturningVoid", CommandType.DELETE, false)
        );
    }

    @ParameterizedTest
    @MethodSource
    void shouldValidateReturnWhenRowsAffectedFalse(final String methodName,
                                                   final CommandType commandType,
                                                   final boolean hasClassParam) {
        final var methodValidator = createMethodValidator();
        final var method = getMethod(methodName);
        final var receivedClassType = hasClassParam ?
                method.getParameters().getFirst().asType() :
                null;

        assertThatNoException().isThrownBy(() ->
                methodValidator.validateWriteReturn(
                        method,
                        receivedClassType,
                        false,
                        commandType,
                        false
                        )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"methodReturningInt", "methodReturningLong", "methodReturningInteger", "methodReturningLongWrapper"})
    void shouldNotThrowExceptionWhenInsertWithoutRowsAffectedReturnsIntOrLong(final String methodName) {
        final var methodValidator = createMethodValidator();
        final var method = getMethod(methodName);

        assertThatCode(() -> methodValidator.validateWriteReturn(
                method,
                null,
                false,
                CommandType.INSERT,
                false
        )).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"methodReturningInt", "methodReturningLong", "methodReturningInteger", "methodReturningLongWrapper"})
    void shouldThrowExceptionWhenUpdateWithoutRowsAffectedReturnsIntOrLong(final String methodName) {
        final var methodValidator = createMethodValidator();
        final var method = getMethod(methodName);

        assertThatThrownBy(() -> methodValidator.validateWriteReturn(
                method,
                null,
                false,
                CommandType.UPDATE,
                false
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("without rowsAffected must return void or the received class type");
    }

    @Test
    void shouldThrowExceptionWhenDeleteWithoutRowsAffectedReturnsClassType() {
        final var methodValidator = createMethodValidator();
        final var method = getMethod("methodReturningUserWithClassParam");
        final var receivedClassType = method.getParameters().getFirst().asType();

        assertThatThrownBy(() -> methodValidator.validateWriteReturn(
                method,
                receivedClassType,
                false,
                CommandType.DELETE,
                false
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("(DELETE) without rowsAffected must return void");
    }

    @ParameterizedTest
    @EnumSource(CommandType.class)
    void shouldAllowMappedReturnWhenFullColumnMapIsTrue(final CommandType commandType) {
        final var methodValidator = createMethodValidator();
        final var method = getMethod("methodReturningString");

        assertThatNoException().isThrownBy(() -> methodValidator.validateWriteReturn(
                method,
                null,
                false,
                commandType,
                true
        ));
    }

    @Test
    void shouldThrowExceptionWhenFullColumnMapReturnsVoid() {
        final var methodValidator = createMethodValidator();
        final var method = getMethod("methodReturningVoid");

        assertThatThrownBy(() -> methodValidator.validateWriteReturn(
                method,
                null,
                false,
                CommandType.INSERT,
                true
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("@FullColumnMap must not return void");
    }

    @Test
    void shouldThrowExceptionWhenFullColumnMapUsesReturnRowsAffected() {
        final var methodValidator = createMethodValidator();
        final var method = getMethod("methodReturningString");

        assertThatThrownBy(() -> methodValidator.validateWriteReturn(
                method,
                null,
                true,
                CommandType.INSERT,
                true
        ))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("@FullColumnMap must not use returnRowsAffected = true");
    }

    @ParameterizedTest
    @ValueSource(strings = {"methodThrowingSQLException", "methodThrowingCustomExceptionWithThrowableConstructor"})
    void shouldValidateExceptionThrow(final String methodName) {
        final var methodValidator = createMethodValidator();
        final var method = ElementFilter.methodsIn(fixture.getEnclosedElements())
                .stream()
                .filter(m -> m.getSimpleName().toString().equals(methodName))
                .findFirst()
                .orElseThrow();
        final var exception = method.getThrownTypes().getFirst();

        assertThatNoException().isThrownBy(() ->
                methodValidator.validateExceptionThrow(method, exception));
    }

    @ParameterizedTest
    @ValueSource(strings = {"methodThrowingCustomExceptionWithoutThrowableConstructor", "methodThrowingCustomExceptionWithTwoArguments"})
    void shouldThrowExceptionWhenCustomExceptionWithoutThrowableConstructor(final String methodName) {
        final var methodValidator = createMethodValidator();
        final var method = ElementFilter.methodsIn(fixture.getEnclosedElements())
                .stream()
                .filter(m -> m.getSimpleName().toString().equals(methodName))
                .findFirst()
                .orElseThrow();
        final var exception = method.getThrownTypes().getFirst();

        assertThatThrownBy(() -> methodValidator.validateExceptionThrow(method, exception))
                .isInstanceOf(InvalidMethodSignatureException.class)
                .hasMessageContaining("create a constructor with a Throwable parameter");
    }

    private static Stream<Arguments> shouldValidateParamsWhenMatching() {
        final Function<ProcessingEnvironment, List<ParamInfo>> listCallback = env -> List.of(
                SimpleParamInfo.builder()
                        .withName("name")
                        .withType(env.getElementUtils().getTypeElement("java.lang.String").asType())
                        .withCustomEnum(true)
                        .withQueryParamName("name")
                        .withConvertMethod("getName")
                        .build(),
                SimpleParamInfo.builder()
                        .withName("age")
                        .withType(env.getElementUtils().getTypeElement("java.lang.Integer").asType())
                        .withCustomEnum(true)
                        .withQueryParamName("age")
                        .withConvertMethod("getAge")
                        .build(),
                SimpleParamInfo.builder()
                        .withName("userEmail")
                        .withType(env.getElementUtils().getTypeElement("java.lang.String").asType())
                        .withCustomEnum(true)
                        .withQueryParamName("email")
                        .withConvertMethod("getEmail")
                        .build()
        );
        final Function<ProcessingEnvironment, Map<String, List<ParamInfo>>> emptyMapCallback = env -> Collections.emptyMap();
        final Function<ProcessingEnvironment, Map<String, List<ParamInfo>>> classPropertyMapCallback = env -> Map.of(
                "name", List.of(
                        SimpleParamInfo.builder()
                                .withName("name")
                                .withType(env.getElementUtils().getTypeElement("java.lang.String").asType())
                                .withCustomEnum(true)
                                .withQueryParamName("name")
                                .withConvertMethod("getName")
                                .build()
                ),
                "age", List.of(
                        SimpleParamInfo.builder()
                                .withName("age")
                                .withType(env.getElementUtils().getTypeElement("java.lang.Integer").asType())
                                .withCustomEnum(true)
                                .withQueryParamName("age")
                                .withConvertMethod("getAge")
                                .build()
                ),
                "email", List.of(
                        SimpleParamInfo.builder()
                                .withName("email")
                                .withType(env.getElementUtils().getTypeElement("java.lang.String").asType())
                                .withCustomEnum(true)
                                .withQueryParamName("email")
                                .withConvertMethod("getEmail")
                                .build()
                )
        );
        return Stream.of(
                Arguments.of(
                        listCallback,
                        emptyMapCallback
                ),
                Arguments.of(
                        listCallback,
                        classPropertyMapCallback
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void shouldValidateParamsWhenMatching(final Function<ProcessingEnvironment, List<ParamInfo>> paramsCallback,
                                          final Function<ProcessingEnvironment, Map<String, List<ParamInfo>>> classPropertyMapCallback) {
        final var methodValidator = createMethodValidator();
        final var method = ElementFilter.methodsIn(fixture.getEnclosedElements())
                .stream()
                .filter(m -> m.getSimpleName().toString().equals("methodWithMatchingParams"))
                .findFirst()
                .orElseThrow();

        final List<ParamInfo> params = paramsCallback.apply(processingEnv);

        final var statementParams = List.of(
                StatementParam.simple("name"),
                StatementParam.simple("age"),
                StatementParam.simple("email")
        );

        assertThatNoException().isThrownBy(() ->
                methodValidator.validateParams(method, params, classPropertyMapCallback.apply(processingEnv), statementParams));
    }


    private static Stream<Arguments> shouldThrowExceptionWhenExtraMethodParams(){
        final Function<ProcessingEnvironment, List<ParamInfo>> listCallback = env -> List.of(
                SimpleParamInfo.builder()
                        .withName("name")
                        .withType(env.getElementUtils().getTypeElement("java.lang.String").asType())
                        .withCustomEnum(true)
                        .withQueryParamName("name")
                        .withConvertMethod("getName")
                        .build(),
                SimpleParamInfo.builder()
                        .withName("age")
                        .withType(env.getElementUtils().getTypeElement("java.lang.Integer").asType())
                        .withCustomEnum(true)
                        .withQueryParamName("age")
                        .withConvertMethod("getAge")
                        .build(),
                SimpleParamInfo.builder()
                        .withName("userEmail")
                        .withType(env.getElementUtils().getTypeElement("java.lang.Integer").asType())
                        .withCustomEnum(true)
                        .withQueryParamName("email")
                        .withConvertMethod("getEmail")
                        .build()
        );
        final Function<ProcessingEnvironment, Map<String, List<ParamInfo>>> emptyMapCallback = env -> Collections.emptyMap();
        final Function<ProcessingEnvironment, Map<String, List<ParamInfo>>> classPropertyMapCallback = env -> Map.of(
                "name", List.of(
                        SimpleParamInfo.builder()
                                .withName("name")
                                .withType(env.getElementUtils().getTypeElement("java.lang.String").asType())
                                .withCustomEnum(true)
                                .withQueryParamName("name")
                                .withConvertMethod("getName")
                                .build()
                ),
                "age", List.of(
                        SimpleParamInfo.builder()
                                .withName("age")
                                .withType(env.getElementUtils().getTypeElement("java.lang.Integer").asType())
                                .withCustomEnum(true)
                                .withQueryParamName("age")
                                .withConvertMethod("getAge")
                                .build()
                ),
                "email", List.of(
                        SimpleParamInfo.builder()
                                .withName("email")
                                .withType(env.getElementUtils().getTypeElement("java.lang.Integer").asType())
                                .withCustomEnum(true)
                                .withQueryParamName("email")
                                .withConvertMethod("getEmail")
                                .build()
                )
        );
        return Stream.of(
                Arguments.of(
                        listCallback,
                        emptyMapCallback
                ),
                Arguments.of(
                        listCallback,
                        classPropertyMapCallback
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void shouldThrowExceptionWhenExtraMethodParams(final Function<ProcessingEnvironment, List<ParamInfo>> paramsCallback,
                                                   final Function<ProcessingEnvironment, Map<String, List<ParamInfo>>> classPropertyMapCallback) {
        final var methodValidator = createMethodValidator();
        final var method = ElementFilter.methodsIn(fixture.getEnclosedElements())
                .stream()
                .filter(m -> m.getSimpleName().toString().equals("methodWithExtraMethodParams"))
                .findFirst()
                .orElseThrow();

        final List<ParamInfo> params = paramsCallback.apply(processingEnv);

        final var statementParams = List.of(
                StatementParam.simple("name"),
                StatementParam.simple("age")
        );

        assertThatThrownBy(() -> methodValidator.validateParams(method, params, classPropertyMapCallback.apply(processingEnv), statementParams))
                .isInstanceOf(MoreParamsThanStatementNeedException.class)
                .hasMessageContaining("has parameters not mapped to statement params");
    }

    private static Stream<Arguments> shouldThrowExceptionWhenExtraStatementParams(){
        final Function<ProcessingEnvironment, List<ParamInfo>> listCallback = env -> List.of(
                SimpleParamInfo.builder()
                        .withName("name")
                        .withType(env.getElementUtils().getTypeElement("java.lang.String").asType())
                        .withCustomEnum(true)
                        .withQueryParamName("name")
                        .withConvertMethod("getName")
                        .build(),
                SimpleParamInfo.builder()
                        .withName("userAge")
                        .withType(env.getElementUtils().getTypeElement("java.lang.String").asType())
                        .withCustomEnum(true)
                        .withQueryParamName("age")
                        .withConvertMethod("getAge")
                        .build()
        );
        final Function<ProcessingEnvironment, Map<String, List<ParamInfo>>> emptyMapCallback = env -> Collections.emptyMap();
        final Function<ProcessingEnvironment, Map<String, List<ParamInfo>>> classPropertyMapCallback = env -> Map.of(
                "name", List.of(
                        SimpleParamInfo.builder()
                                .withName("name")
                                .withType(env.getElementUtils().getTypeElement("java.lang.String").asType())
                                .withCustomEnum(true)
                                .withQueryParamName("name")
                                .withConvertMethod("getName")
                                .build()
                ),
                "age", List.of(
                        SimpleParamInfo.builder()
                                .withName("age")
                                .withType(env.getElementUtils().getTypeElement("java.lang.String").asType())
                                .withCustomEnum(true)
                                .withQueryParamName("age")
                                .withConvertMethod("getAge")
                                .build()
                )
        );
        return Stream.of(
                Arguments.of(
                        listCallback,
                        emptyMapCallback
                ),
                Arguments.of(
                        listCallback,
                        classPropertyMapCallback
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void shouldThrowExceptionWhenExtraStatementParams(final Function<ProcessingEnvironment, List<ParamInfo>> paramsCallback,
                                                      final Function<ProcessingEnvironment, Map<String, List<ParamInfo>>> classPropertyMapCallback) {
        final var methodValidator = createMethodValidator();
        final var method = ElementFilter.methodsIn(fixture.getEnclosedElements())
                .stream()
                .filter(m -> m.getSimpleName().toString().equals("methodWithExtraStatementParams"))
                .findFirst()
                .orElseThrow();
        final List<ParamInfo> params = paramsCallback.apply(processingEnv);

        final var statementParams = List.of(
                StatementParam.simple("name"),
                StatementParam.simple("userAge")
        );

        assertThatThrownBy(() -> methodValidator.validateParams(method, params, classPropertyMapCallback.apply(processingEnv), statementParams))
                .isInstanceOf(InvalidInputParamException.class)
                .hasMessageContaining("were not found in method parameters");
    }

    private ExecutableElement getMethod(final String methodName) {
        return ElementFilter.methodsIn(fixture.getEnclosedElements())
                .stream()
                .filter(m -> m.getSimpleName().toString().equals(methodName))
                .findFirst()
                .orElseThrow();
    }

}
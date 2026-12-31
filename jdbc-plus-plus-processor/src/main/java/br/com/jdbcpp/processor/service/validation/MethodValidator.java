package br.com.jdbcpp.processor.service.validation;

import br.com.jdbcpp.api.method.write.CommandType;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import br.com.jdbcpp.processor.dto.statement.StatementParam;
import br.com.jdbcpp.processor.exception.InvalidInputParamException;
import br.com.jdbcpp.processor.exception.InvalidMethodSignatureException;
import br.com.jdbcpp.processor.exception.MoreParamsThanStatementNeedException;
import br.com.jdbcpp.processor.util.StringUtil;
import org.jspecify.annotations.Nullable;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Types;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.Objects.nonNull;

public final class MethodValidator {

    private final List<TypeMirror> allowedReturnsRowsAffected;
    private final Types types;
    private final TypeMirror throwable;
    private final TypeMirror sqlException;

    public MethodValidator(final Types types,
                           final TypeMirror longType,
                           final TypeMirror integerType,
                           final TypeMirror throwable,
                           final TypeMirror sqlException) {
        allowedReturnsRowsAffected = List.of(
                longType,
                integerType,
                types.getPrimitiveType(TypeKind.LONG),
                types.getPrimitiveType(TypeKind.INT)
        );
        this.types = types;
        this.throwable = throwable;
        this.sqlException = sqlException;
    }

    public void validateReadReturn(final ExecutableElement method) throws InvalidMethodSignatureException {
        if (method.getReturnType().getKind() == TypeKind.VOID) {
            final var message = String.format(
                    "Method %s is annotated with @Query but returns void",
                    method.getSimpleName()
            );
            throw new InvalidMethodSignatureException(message, method);
        }
    }

    public void validateWriteReturn(final ExecutableElement method,
                                    @Nullable final TypeMirror receivedClassType,
                                    final boolean returnRowsAffected,
                                    final CommandType commandType,
                                    final boolean fullColumnMap) throws InvalidMethodSignatureException {
        if (fullColumnMap) {
            validateFullColumnMapReturn(method, returnRowsAffected, commandType);
            return;
        }

        if (returnRowsAffected) {
            validateRowsAffectedReturn(method, commandType);
            return;
        }

        switch (commandType) {
            case INSERT -> {
                // INSERT may return void or a generated-key value of any JDBC-mappable type.
            }
            case UPDATE -> validateUpdateReturn(method, receivedClassType);
            case DELETE -> validateDeleteReturn(method);
        }
    }

    private void validateFullColumnMapReturn(final ExecutableElement method,
                                             final boolean returnRowsAffected,
                                             final CommandType commandType)
            throws InvalidMethodSignatureException {
        if (returnRowsAffected) {
            final var message = String.format(
                    "Method %s (%s) annotated with @FullColumnMap must not use returnRowsAffected = true",
                    method.getSimpleName(),
                    commandType
            );
            throw new InvalidMethodSignatureException(message, method);
        }
        if (method.getReturnType().getKind() == TypeKind.VOID) {
            final var message = String.format(
                    "Method %s (%s) annotated with @FullColumnMap must not return void",
                    method.getSimpleName(),
                    commandType
            );
            throw new InvalidMethodSignatureException(message, method);
        }
    }

    private void validateRowsAffectedReturn(final ExecutableElement method,
                                            final CommandType commandType) throws InvalidMethodSignatureException {
        if (allowedReturnsRowsAffected.contains(method.getReturnType())) {
            return;
        }

        final var message = String.format(
                "A method %s (%s) is defined to return rows affected, but return is not int or long",
                method.getSimpleName(),
                commandType
        );
        throw new InvalidMethodSignatureException(message, method);
    }

    private void validateUpdateReturn(final ExecutableElement method,
                                      @Nullable final TypeMirror receivedClassType)
            throws InvalidMethodSignatureException {
        final var returnType = method.getReturnType();
        if (returnType.getKind() == TypeKind.VOID) {
            return;
        }
        if (nonNull(receivedClassType) && types.isSameType(returnType, receivedClassType)) {
            return;
        }

        final var message = String.format(
                "A method %s (UPDATE) without rowsAffected must return void or the received class type",
                method.getSimpleName()
        );
        throw new InvalidMethodSignatureException(message, method);
    }

    private void validateDeleteReturn(final ExecutableElement method)
            throws InvalidMethodSignatureException {
        if (method.getReturnType().getKind() == TypeKind.VOID) {
            return;
        }

        final var message = String.format(
                "A method %s (DELETE) without rowsAffected must return void",
                method.getSimpleName()
        );
        throw new InvalidMethodSignatureException(message, method);
    }

    public void validateParams(final ExecutableElement method,
                               final List<ParamInfo> params,
                               final Map<String, List<ParamInfo>> classPropertyMap,
                               final List<StatementParam> statementParams) throws InvalidInputParamException,
            MoreParamsThanStatementNeedException {

        final var statementParameterNames = statementParamNames(statementParams);
        final var methodParameterNames = methodParamNames(params, classPropertyMap);

        final var statementParametersMissingFromMethod = difference(statementParameterNames, methodParameterNames);
        if (!statementParametersMissingFromMethod.isEmpty()) {
            final var message = String.format(
                    "Statement params used by method %s were not found in method parameters: %s",
                    method.getSimpleName(),
                    statementParametersMissingFromMethod
            );
            throw new InvalidInputParamException(message, method);
        }

        final var methodParametersUnusedByStatement = difference(methodParameterNames, statementParameterNames);
        if (!methodParametersUnusedByStatement.isEmpty()) {
            final var message = String.format(
                    "Method %s has parameters not mapped to statement params: %s",
                    method.getSimpleName(),
                    methodParametersUnusedByStatement
            );
            throw new MoreParamsThanStatementNeedException(message, method);
        }
    }

    private static Set<String> statementParamNames(final List<StatementParam> statementParams) {
        return statementParams.stream()
                .map(StatementParam::name)
                .map(StringUtil::camelToSnakeCase)
                .collect(Collectors.toSet());
    }

    private static Set<String> methodParamNames(final List<ParamInfo> params,
                                                final Map<String, List<ParamInfo>> classPropertyMap) {
        if (!classPropertyMap.isEmpty()) {
            return classPropertyMap.values().stream()
                    .map(List::getLast)
                    .map(SimpleParamInfo.class::cast)
                    .map(SimpleParamInfo::getQueryParamName)
                    .collect(Collectors.toSet());
        }

        return params.stream()
                .filter(SimpleParamInfo.class::isInstance)
                .map(SimpleParamInfo.class::cast)
                .map(MethodValidator::extractParamName)
                .collect(Collectors.toSet());
    }

    private static Set<String> difference(final Set<String> source, final Set<String> toRemove) {
        final var result = new HashSet<>(source);
        result.removeAll(toRemove);
        return result;
    }

    private static String extractParamName(final SimpleParamInfo p) {
        return p.getName().equals(p.getQueryParamName()) ?
                p.getName() :
                p.getQueryParamName();
    }

    public void validateExceptionThrow(final ExecutableElement method,
                                       final TypeMirror exception) throws InvalidMethodSignatureException {
        if (types.isSameType(exception, sqlException)) {
            return;
        }

        final var exceptionElement = types.asElement(exception);
        if (exceptionElement instanceof TypeElement exceptionType) {
            final var hasThrowableConstructor = ElementFilter.constructorsIn(exceptionType.getEnclosedElements())
                    .stream()
                    .anyMatch(c -> c.getParameters().size() == 1
                            && types.isSameType(c.getParameters().getFirst().asType(), throwable));
            if (hasThrowableConstructor) {
                return;
            }
        }

        final var message = String.format(
                "For method %s throw a custom exception %s create a constructor with a Throwable parameter ",
                method.getSimpleName(),
                exception
        );
        throw new InvalidMethodSignatureException(message, method);
    }

}

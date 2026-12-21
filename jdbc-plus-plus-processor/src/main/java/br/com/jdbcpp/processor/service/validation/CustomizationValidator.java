package br.com.jdbcpp.processor.service.validation;

import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.exception.InvalidMethodSignatureException;
import org.jspecify.annotations.Nullable;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.util.List;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

public final class CustomizationValidator {

    private final Elements elements;
    private final Types types;
    private final TypeMirror resultSet;
    private final TypeMirror sqlException;
    private final TypeMirror runtimeException;
    private final TypeMirror error;

    public CustomizationValidator(final Elements elements,
                                  final Types types,
                                  final TypeMirror resultSet,
                                  final TypeMirror sqlException,
                                  final TypeMirror runtimeException,
                                  final TypeMirror error) {
        this.elements = elements;
        this.types = types;
        this.resultSet = resultSet;
        this.sqlException = sqlException;
        this.runtimeException = runtimeException;
        this.error = error;
    }

    public void validateFullColumnMap(final ExecutableElement method,
                                      final TypeElement daoType,
                                      final TypeMirror expectedResultType,
                                      @Nullable final OperationCustomize operationCustomize)
            throws InvalidMethodSignatureException {
        if (isNull(operationCustomize) || isNull(operationCustomize.fullColumnMap())) {
            return;
        }

        final var mapperName = operationCustomize.fullColumnMap();
        if (mapperName.isBlank()) {
            throw new InvalidMethodSignatureException(
                    String.format(
                            "Method %s annotated with @FullColumnMap must declare a non-blank mapper method name",
                            method.getSimpleName()
                    ),
                    method
            );
        }

        if (!operationCustomize.columnMapRange().isEmpty()) {
            throw new InvalidMethodSignatureException(
                    String.format(
                            "Method %s cannot combine @FullColumnMap with @ColumnMapRange",
                            method.getSimpleName()
                    ),
                    method
            );
        }

        if (nonNull(operationCustomize.resultSetMap())) {
            throw new InvalidMethodSignatureException(
                    String.format(
                            "Method %s cannot combine @FullColumnMap with @ResultSetMap",
                            method.getSimpleName()
                    ),
                    method
            );
        }

        final var mapper = resolveMapper(method, daoType, mapperName);
        validateModifiers(method, daoType, mapper);
        validateThrownTypes(method, mapper);
        validateReturnType(method, mapper, expectedResultType);
    }

    private ExecutableElement resolveMapper(final ExecutableElement method,
                                            final TypeElement daoType,
                                            final String mapperName)
            throws InvalidMethodSignatureException {
        final var candidates = ElementFilter.methodsIn(elements.getAllMembers(daoType)).stream()
                .filter(m -> m.getSimpleName().toString().equals(mapperName))
                .filter(m -> m.getParameters().size() == 1)
                .filter(m -> types.isSameType(m.getParameters().getFirst().asType(), resultSet))
                .toList();

        final var distinctCandidates = removeOverriddenCandidates(candidates);
        if (distinctCandidates.isEmpty()) {
            throw new InvalidMethodSignatureException(
                    String.format(
                            "Method %s annotated with @FullColumnMap references mapper %s, but no method %s(java.sql.ResultSet) was found in %s",
                            method.getSimpleName(),
                            mapperName,
                            mapperName,
                            daoType.getQualifiedName()
                    ),
                    method
            );
        }

        if (distinctCandidates.size() > 1) {
            throw new InvalidMethodSignatureException(
                    String.format(
                            "Method %s annotated with @FullColumnMap references ambiguous mapper %s",
                            method.getSimpleName(),
                            mapperName
                    ),
                    method
            );
        }

        return distinctCandidates.getFirst();
    }

    private List<ExecutableElement> removeOverriddenCandidates(final List<ExecutableElement> candidates) {
        return candidates.stream()
                .filter(candidate -> candidates.stream()
                        .noneMatch(other -> other != candidate && isMoreSpecific(other, candidate)))
                .toList();
    }

    private boolean isMoreSpecific(final ExecutableElement other, final ExecutableElement candidate) {
        final var otherType = other.getEnclosingElement().asType();
        final var candidateType = candidate.getEnclosingElement().asType();
        return !types.isSameType(otherType, candidateType)
                && types.isSubtype(otherType, candidateType);
    }

    private void validateModifiers(final ExecutableElement method,
                                   final TypeElement daoType,
                                   final ExecutableElement mapper)
            throws InvalidMethodSignatureException {
        final var modifiers = mapper.getModifiers();
        if (modifiers.contains(Modifier.STATIC)) {
            throw new InvalidMethodSignatureException(
                    String.format(
                            "Method %s annotated with @FullColumnMap references mapper %s, which must be an instance method",
                            method.getSimpleName(),
                            mapper.getSimpleName()
                    ),
                    method
            );
        }
        if (modifiers.contains(Modifier.PRIVATE)) {
            throw new InvalidMethodSignatureException(
                    String.format(
                            "Method %s annotated with @FullColumnMap references mapper %s, which must not be private",
                            method.getSimpleName(),
                            mapper.getSimpleName()
                    ),
                    method
            );
        }
        if (modifiers.contains(Modifier.ABSTRACT)) {
            throw new InvalidMethodSignatureException(
                    String.format(
                            "Method %s annotated with @FullColumnMap references mapper %s, which must be a concrete method",
                            method.getSimpleName(),
                            mapper.getSimpleName()
                    ),
                    method
            );
        }
        if (!modifiers.contains(Modifier.PUBLIC) && !modifiers.contains(Modifier.PROTECTED)) {
            final var mapperPackage = elements.getPackageOf(mapper.getEnclosingElement()).getQualifiedName();
            final var daoPackage = elements.getPackageOf(daoType).getQualifiedName();
            if (!mapperPackage.equals(daoPackage)) {
                throw new InvalidMethodSignatureException(
                        String.format(
                                "Method %s annotated with @FullColumnMap references mapper %s, which must be public or protected when declared outside the DAO package",
                                method.getSimpleName(),
                                mapper.getSimpleName()
                        ),
                        method
                );
            }
        }
    }

    private void validateThrownTypes(final ExecutableElement method,
                                     final ExecutableElement mapper)
            throws InvalidMethodSignatureException {
        for (final var thrown : mapper.getThrownTypes()) {
            if (!isAllowedThrownType(thrown)) {
                throw new InvalidMethodSignatureException(
                        String.format(
                                "Method %s annotated with @FullColumnMap references mapper %s, which declares unsupported checked exception %s; only java.sql.SQLException or unchecked exceptions are allowed",
                                method.getSimpleName(),
                                mapper.getSimpleName(),
                                thrown
                        ),
                        method
                );
            }
        }
    }

    private boolean isAllowedThrownType(final TypeMirror thrown) {
        return types.isSubtype(thrown, sqlException)
                || types.isSubtype(thrown, runtimeException)
                || types.isSubtype(thrown, error);
    }

    private void validateReturnType(final ExecutableElement method,
                                    final ExecutableElement mapper,
                                    final TypeMirror expectedResultType)
            throws InvalidMethodSignatureException {
        final var mapperReturnType = mapper.getReturnType();
        if (!isAssignableWithBoxing(mapperReturnType, expectedResultType)) {
            throw new InvalidMethodSignatureException(
                    String.format(
                            "Method %s annotated with @FullColumnMap references mapper %s with return type %s, which is not assignable to %s",
                            method.getSimpleName(),
                            mapper.getSimpleName(),
                            mapperReturnType,
                            expectedResultType
                    ),
                    method
            );
        }
    }

    private boolean isAssignableWithBoxing(final TypeMirror from, final TypeMirror to) {
        if (types.isAssignable(from, to)) {
            return true;
        }
        if (from.getKind().isPrimitive()) {
            final var boxedFrom = types.boxedClass((PrimitiveType) from).asType();
            if (types.isAssignable(boxedFrom, to)) {
                return true;
            }
        }
        if (to.getKind().isPrimitive()) {
            final var boxedTo = types.boxedClass((PrimitiveType) to).asType();
            if (types.isAssignable(from, boxedTo)) {
                return true;
            }
        }
        return false;
    }

}

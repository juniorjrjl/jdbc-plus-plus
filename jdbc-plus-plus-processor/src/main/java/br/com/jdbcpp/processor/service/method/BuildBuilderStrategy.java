package br.com.jdbcpp.processor.service.method;

import br.com.jdbcpp.api.output.PropStrategy;
import br.com.jdbcpp.processor.dto.ParamKind;
import br.com.jdbcpp.processor.dto.result.BuilderStrategyInfo;
import br.com.jdbcpp.processor.dto.result.SelectReturnStrategy;
import br.com.jdbcpp.processor.dto.result.SetterStrategy;
import br.com.jdbcpp.processor.exception.InvalidSelectResultMappingException;
import br.com.jdbcpp.processor.util.CollectionUtil;
import br.com.jdbcpp.processor.util.TypeUtil;
import org.jspecify.annotations.Nullable;

import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.type.WildcardType;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

public final class BuildBuilderStrategy {

    private final Types types;
    private final Elements elements;
    private final CollectionUtil collectionUtil;
    private final PropertyTypeSupport propertyTypeSupport;

    public BuildBuilderStrategy(final Types types,
                                final Elements elements,
                                final TypeUtil typeUtil,
                                final CollectionUtil collectionUtil) {
        this.types = types;
        this.elements = elements;
        this.collectionUtil = collectionUtil;
        this.propertyTypeSupport = new PropertyTypeSupport(typeUtil, collectionUtil);
    }

    public BuilderResolution resolve(final TypeMirror typeMirror,
                                     final BuilderStrategyInfo builderInfo,
                                     final String methodName)
            throws InvalidSelectResultMappingException {
        final var targetType = requireDeclaredTargetType(typeMirror, methodName);
        final var targetElement = (TypeElement) types.asElement(targetType);
        final var factoryMethod = findFactoryMethod(targetElement, builderInfo.factoryMethod(), methodName);

        if (!factoryMethod.getModifiers().contains(Modifier.PUBLIC)
                || !factoryMethod.getModifiers().contains(Modifier.STATIC)
                || factoryMethod.getModifiers().contains(Modifier.ABSTRACT)) {
            throw mappingException(
                    "For use builder strategy with method %s, the builder factory method %s in class %s must be public static and non-abstract",
                    methodName,
                    builderInfo.factoryMethod(),
                    targetElement.getQualifiedName()
            );
        }

        if (!factoryMethod.getParameters().isEmpty()) {
            throw mappingException(
                    "For use builder strategy with method %s, the builder factory method %s in class %s must have no parameters",
                    methodName,
                    builderInfo.factoryMethod(),
                    targetElement.getQualifiedName()
            );
        }

        final var resolvedBuilderType = resolveBuilderType(
                targetType,
                factoryMethod,
                builderInfo.factoryMethod(),
                methodName
        );
        final var builderElement = (TypeElement) types.asElement(resolvedBuilderType);
        if (!builderElement.getModifiers().contains(Modifier.PUBLIC)) {
            throw mappingException(
                    "For use builder strategy with method %s, the builder type %s returned by %s must be public",
                    methodName,
                    builderElement.getQualifiedName(),
                    builderInfo.factoryMethod()
            );
        }

        validateTerminalMethod(
                targetType,
                resolvedBuilderType,
                builderElement,
                builderInfo.terminalMethod(),
                methodName
        );

        final var fields = builderElement.getEnclosedElements().stream()
                .filter(e -> e.getKind() == ElementKind.FIELD)
                .map(VariableElement.class::cast)
                .filter(field -> !field.getModifiers().contains(Modifier.STATIC))
                .toList();

        if (fields.isEmpty()) {
            throw mappingException(
                    "For use builder strategy with method %s, no fields found in builder %s",
                    methodName,
                    builderElement.getQualifiedName()
            );
        }

        final var mappedProperties = fields.stream()
                .map(field -> mapProperty(field, resolvedBuilderType))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();

        final var useIndexBasedAccess = shouldUseIndexBasedAccess(mappedProperties, builderElement);
        final var builderMethods = allMethods(builderElement);
        final var strategies = new ArrayList<SelectReturnStrategy<?>>(mappedProperties.size());

        for (final var property : mappedProperties) {
            final var builderSetterName = builderSetterName(property, builderInfo);
            final var builderSetter = findBuilderSetter(
                    property,
                    builderSetterName,
                    resolvedBuilderType,
                    builderElement,
                    builderMethods,
                    methodName
            );
            final var index = useIndexBasedAccess ? property.strategy().getResultSetIndex() : null;
            strategies.add(new SetterStrategy(
                    builderSetter,
                    property.customReturnType(),
                    property.name(),
                    property.type(),
                    property.paramKind(),
                    List.of(),
                    property.genericType(),
                    index
            ));
        }

        final var resolvedInfo = builderInfo.withFactoryHasTypeParameters(
                needsExplicitFactoryTypeArguments(targetType, factoryMethod)
        );
        return new BuilderResolution(resolvedInfo, List.copyOf(strategies));
    }

    private DeclaredType requireDeclaredTargetType(final TypeMirror typeMirror,
                                                   final String methodName)
            throws InvalidSelectResultMappingException {
        if (!(typeMirror instanceof DeclaredType declaredType)) {
            throw mappingException(
                    "For use builder strategy with method %s, the result type %s must be a declared class or record",
                    methodName,
                    typeMirror
            );
        }
        if (containsTypeVariableOrWildcard(declaredType)) {
            throw mappingException(
                    "For use builder strategy with method %s, the result type %s must not contain unresolved type variables or wildcards",
                    methodName,
                    typeMirror
            );
        }
        return declaredType;
    }

    private ExecutableElement findFactoryMethod(final TypeElement targetElement,
                                                final String factoryMethodName,
                                                final String methodName)
            throws InvalidSelectResultMappingException {
        final var candidates = targetElement.getEnclosedElements().stream()
                .filter(e -> e.getKind() == ElementKind.METHOD)
                .map(ExecutableElement.class::cast)
                .filter(e -> e.getSimpleName().contentEquals(factoryMethodName))
                .toList();

        if (candidates.isEmpty()) {
            throw mappingException(
                    "For use builder strategy with method %s, a class %s must have a public static builder factory method named %s",
                    methodName,
                    targetElement.getQualifiedName(),
                    factoryMethodName
            );
        }
        if (candidates.size() > 1) {
            throw mappingException(
                    "For use builder strategy with method %s, a class %s must have only one builder factory method named %s",
                    methodName,
                    targetElement.getQualifiedName(),
                    factoryMethodName
            );
        }
        return candidates.getFirst();
    }

    private DeclaredType resolveBuilderType(final DeclaredType targetType,
                                            final ExecutableElement factoryMethod,
                                            final String factoryMethodName,
                                            final String methodName)
            throws InvalidSelectResultMappingException {
        final var targetTypeArguments = targetType.getTypeArguments();
        final var factoryTypeParameters = factoryMethod.getTypeParameters();
        TypeMirror returnType = factoryMethod.getReturnType();

        if (!factoryTypeParameters.isEmpty()) {
            if (targetTypeArguments.isEmpty()) {
                throw mappingException(
                        "For use builder strategy with method %s, the generic builder factory method %s in class %s requires a parameterized result type",
                        methodName,
                        factoryMethodName,
                        ((TypeElement) factoryMethod.getEnclosingElement()).getQualifiedName()
                );
            }
            if (targetTypeArguments.size() != factoryTypeParameters.size()) {
                throw mappingException(
                        "For use builder strategy with method %s, the generic builder factory method %s in class %s must declare the same number of type parameters as the result type",
                        methodName,
                        factoryMethodName,
                        ((TypeElement) factoryMethod.getEnclosingElement()).getQualifiedName()
                );
            }
            final var substitutions = new HashMap<Element, TypeMirror>();
            for (var i = 0; i < factoryTypeParameters.size(); i++) {
                substitutions.put(factoryTypeParameters.get(i), targetTypeArguments.get(i));
            }
            returnType = substitute(returnType, substitutions, factoryMethodName, methodName);
        }

        if (!(returnType instanceof DeclaredType builderType)) {
            throw mappingException(
                    "For use builder strategy with method %s, the builder factory method %s in class %s must return a declared builder type",
                    methodName,
                    factoryMethodName,
                    ((TypeElement) factoryMethod.getEnclosingElement()).getQualifiedName()
            );
        }

        if (containsTypeVariableOrWildcard(builderType)) {
            throw mappingException(
                    "For use builder strategy with method %s, the builder type returned by %s must not contain unresolved type variables or wildcards",
                    methodName,
                    factoryMethodName
            );
        }

        final var builderElement = (TypeElement) types.asElement(builderType);
        if (!builderElement.getTypeParameters().isEmpty()
                && builderElement.getTypeParameters().size() != builderType.getTypeArguments().size()) {
            throw mappingException(
                    "For use builder strategy with method %s, the generic builder type %s returned by %s must be parameterized",
                    methodName,
                    builderElement.getQualifiedName(),
                    factoryMethodName
            );
        }
        return builderType;
    }

    private TypeMirror substitute(final TypeMirror type,
                                  final Map<Element, TypeMirror> substitutions,
                                  final String factoryMethodName,
                                  final String methodName)
            throws InvalidSelectResultMappingException {
        if (type instanceof TypeVariable typeVariable) {
            final var replacement = substitutions.get(typeVariable.asElement());
            return isNull(replacement) ? type : replacement;
        }

        if (type instanceof DeclaredType declaredType) {
            final var typeArguments = declaredType.getTypeArguments();
            if (typeArguments.isEmpty()) {
                return declaredType;
            }
            final var substitutedArguments = new TypeMirror[typeArguments.size()];
            for (var i = 0; i < typeArguments.size(); i++) {
                substitutedArguments[i] = substitute(
                        typeArguments.get(i),
                        substitutions,
                        factoryMethodName,
                        methodName
                );
            }
            try {
                final var typeElement = (TypeElement) declaredType.asElement();
                if (declaredType.getEnclosingType().getKind() == TypeKind.DECLARED) {
                    final var enclosing = (DeclaredType) substitute(
                            declaredType.getEnclosingType(),
                            substitutions,
                            factoryMethodName,
                            methodName
                    );
                    return types.getDeclaredType(enclosing, typeElement, substitutedArguments);
                }
                return types.getDeclaredType(typeElement, substitutedArguments);
            } catch (final IllegalArgumentException e) {
                throw mappingException(
                        "For use builder strategy with method %s, the builder factory method %s cannot resolve the builder type for the result type",
                        methodName,
                        factoryMethodName
                );
            }
        }

        if (type instanceof ArrayType arrayType) {
            final var component = substitute(
                    arrayType.getComponentType(),
                    substitutions,
                    factoryMethodName,
                    methodName
            );
            return types.getArrayType(component);
        }

        return type;
    }

    private void validateTerminalMethod(final DeclaredType targetType,
                                        final DeclaredType builderType,
                                        final TypeElement builderElement,
                                        final String terminalMethodName,
                                        final String methodName)
            throws InvalidSelectResultMappingException {
        final var namedMethods = allMethods(builderElement).stream()
                .filter(method -> method.getSimpleName().contentEquals(terminalMethodName))
                .toList();

        final var validMethods = namedMethods.stream()
                .filter(method -> method.getModifiers().contains(Modifier.PUBLIC))
                .filter(method -> !method.getModifiers().contains(Modifier.STATIC))
                .filter(method -> !method.getModifiers().contains(Modifier.ABSTRACT))
                .filter(method -> method.getParameters().isEmpty())
                .toList();

        if (validMethods.isEmpty()) {
            throw mappingException(
                    "For use builder strategy with method %s, the builder %s must have a public instance terminal method named %s with no parameters",
                    methodName,
                    builderElement.getQualifiedName(),
                    terminalMethodName
            );
        }
        if (validMethods.size() > 1) {
            throw mappingException(
                    "For use builder strategy with method %s, the builder %s must have only one terminal method named %s",
                    methodName,
                    builderElement.getQualifiedName(),
                    terminalMethodName
            );
        }

        final var terminalMethod = validMethods.getFirst();
        final var terminalType = executableType(builderType, terminalMethod);
        final var returnType = terminalType.getReturnType();
        if (!types.isAssignable(returnType, targetType)) {
            throw mappingException(
                    "For use builder strategy with method %s, the builder terminal method %s in builder %s must return %s",
                    methodName,
                    terminalMethodName,
                    builderElement.getQualifiedName(),
                    targetType
            );
        }
    }

    private Optional<FieldMapping> mapProperty(final VariableElement field,
                                               final DeclaredType builderType) {
        final var propStrategy = field.getAnnotation(PropStrategy.class);
        if (nonNull(propStrategy) && propStrategy.ignore()) {
            return Optional.empty();
        }

        final var fieldName = field.getSimpleName().toString();
        final var fieldType = withoutTypeAnnotations(memberType(builderType, field));
        final var customReturnType = isNull(propStrategy) ? null : propStrategy.typeCustomize().getType();
        final var paramKind = propertyTypeSupport.determineParamKind(fieldType);
        final var genericType = collectionUtil.getCollectionElementType(fieldType);
        final var resultSetIndex = isNull(propStrategy) ? -1 : propStrategy.resultSetIndex();
        final var explicitBuilderMethod = isNull(propStrategy) ? null : propStrategy.value();
        final var strategy = new SetterStrategy(
                fieldName,
                customReturnType,
                fieldName,
                fieldType,
                paramKind,
                List.of(),
                genericType,
                resultSetIndex
        );
        return Optional.of(new FieldMapping(
                fieldName,
                fieldType,
                paramKind,
                genericType,
                customReturnType,
                explicitBuilderMethod,
                strategy
        ));
    }

    private boolean shouldUseIndexBasedAccess(final List<FieldMapping> properties,
                                              final TypeElement builderElement)
            throws InvalidSelectResultMappingException {
        if (properties.isEmpty()) {
            return false;
        }

        final var allHaveIndexes = properties.stream()
                .allMatch(property -> nonNull(property.strategy().getResultSetIndex())
                        && property.strategy().getResultSetIndex() != -1);
        if (!allHaveIndexes) {
            return false;
        }

        final var indexes = properties.stream()
                .map(property -> property.strategy().getResultSetIndex())
                .toList();
        final var min = Collections.min(indexes);
        if (min != 1) {
            throw mappingException(
                    "For use builder strategy, a builder %s must have a minimum result set index of 1",
                    builderElement.getQualifiedName()
            );
        }
        final var max = Collections.max(indexes);
        if (!IntStream.range(min, max + 1).allMatch(indexes::contains)) {
            throw mappingException(
                    "For use builder strategy, a result set not using sequential numbers in builder %s",
                    builderElement.getQualifiedName()
            );
        }
        return true;
    }

    private String findBuilderSetter(final FieldMapping property,
                                     final String builderSetterName,
                                     final DeclaredType builderType,
                                     final TypeElement builderElement,
                                     final List<ExecutableElement> builderMethods,
                                     final String methodName)
            throws InvalidSelectResultMappingException {
        final var namedMethods = builderMethods.stream()
                .filter(method -> method.getSimpleName().contentEquals(builderSetterName))
                .toList();

        if (namedMethods.isEmpty()) {
            throw mappingException(
                    "For use builder strategy with method %s, no builder setter found for property '%s' in builder %s; expected method '%s'",
                    methodName,
                    property.name(),
                    builderElement.getQualifiedName(),
                    builderSetterName
            );
        }

        final var compatibleMethods = new ArrayList<ExecutableElement>();
        for (final var method : namedMethods) {
            if (!method.getModifiers().contains(Modifier.PUBLIC)
                    || method.getModifiers().contains(Modifier.STATIC)
                    || method.getModifiers().contains(Modifier.ABSTRACT)) {
                continue;
            }
            if (method.getParameters().size() != 1) {
                continue;
            }

            final var methodType = executableType(builderType, method);
            final var parameterType = methodType.getParameterTypes().getFirst();
            if (isNull(property.customReturnType())
                    && !isAssignableWithBoxing(property.type(), parameterType)) {
                continue;
            }
            if (!types.isAssignable(methodType.getReturnType(), builderType)) {
                continue;
            }
            compatibleMethods.add(method);
        }

        if (compatibleMethods.isEmpty()) {
            throw mappingException(
                    "For use builder strategy with method %s, builder setter method '%s' on builder %s must be a public fluent instance method with one parameter compatible with property '%s' of type %s",
                    methodName,
                    builderSetterName,
                    builderElement.getQualifiedName(),
                    property.name(),
                    property.type()
            );
        }
        if (compatibleMethods.size() > 1) {
            throw mappingException(
                    "For use builder strategy with method %s, builder setter method '%s' on builder %s is ambiguous: multiple compatible overloads exist",
                    methodName,
                    builderSetterName,
                    builderElement.getQualifiedName()
            );
        }

        return compatibleMethods.getFirst().getSimpleName().toString();
    }

    private boolean isAssignableWithBoxing(final TypeMirror source,
                                           final TypeMirror target) {
        return types.isAssignable(box(source), box(target));
    }

    private TypeMirror box(final TypeMirror type) {
        if (type instanceof PrimitiveType primitiveType) {
            return types.boxedClass(primitiveType).asType();
        }
        return type;
    }

    private boolean needsExplicitFactoryTypeArguments(final DeclaredType targetType,
                                                      final ExecutableElement factoryMethod) {
        return !targetType.getTypeArguments().isEmpty()
                && !factoryMethod.getTypeParameters().isEmpty();
    }

    private boolean containsTypeVariableOrWildcard(final TypeMirror type) {
        if (type instanceof TypeVariable || type instanceof WildcardType) {
            return true;
        }
        if (type instanceof DeclaredType declaredType) {
            for (final var argument : declaredType.getTypeArguments()) {
                if (containsTypeVariableOrWildcard(argument)) {
                    return true;
                }
            }
            if (declaredType.getEnclosingType().getKind() == TypeKind.DECLARED
                    && containsTypeVariableOrWildcard(declaredType.getEnclosingType())) {
                return true;
            }
        }
        if (type instanceof ArrayType arrayType) {
            return containsTypeVariableOrWildcard(arrayType.getComponentType());
        }
        return false;
    }

    private List<ExecutableElement> allMethods(final TypeElement typeElement) {
        final var methods = ElementFilter.methodsIn(elements.getAllMembers(typeElement));
        final var result = new ArrayList<ExecutableElement>();
        for (final var method : methods) {
            final var overridden = methods.stream()
                    .filter(other -> other != method)
                    .anyMatch(other -> elements.overrides(other, method, typeElement));
            if (!overridden) {
                result.add(method);
            }
        }
        return result;
    }

    private TypeMirror memberType(final DeclaredType containingType,
                                  final Element member) {
        try {
            return types.asMemberOf(containingType, member);
        } catch (final IllegalArgumentException e) {
            return member.asType();
        }
    }

    private TypeMirror withoutTypeAnnotations(final TypeMirror type) {
        if (type instanceof PrimitiveType) {
            return types.getPrimitiveType(type.getKind());
        }
        if (type instanceof ArrayType arrayType) {
            return types.getArrayType(withoutTypeAnnotations(arrayType.getComponentType()));
        }
        if (type instanceof DeclaredType declaredType) {
            final var typeElement = (TypeElement) declaredType.asElement();
            final var typeArguments = declaredType.getTypeArguments().stream()
                    .map(this::withoutTypeAnnotations)
                    .toArray(TypeMirror[]::new);
            if (declaredType.getEnclosingType().getKind() == TypeKind.DECLARED) {
                try {
                    final var enclosing = (DeclaredType) withoutTypeAnnotations(declaredType.getEnclosingType());
                    return types.getDeclaredType(enclosing, typeElement, typeArguments);
                } catch (final IllegalArgumentException ignored) {
                    // Fall through for static nested types whose enclosing type is not an inner-type argument.
                }
            }
            try {
                if (typeArguments.length == 0) {
                    return types.getDeclaredType(typeElement);
                }
                return types.getDeclaredType(typeElement, typeArguments);
            } catch (final IllegalArgumentException ignored) {
                return type;
            }
        }
        if (type instanceof WildcardType wildcardType) {
            final var extendsBound = isNull(wildcardType.getExtendsBound())
                    ? null
                    : withoutTypeAnnotations(wildcardType.getExtendsBound());
            final var superBound = isNull(wildcardType.getSuperBound())
                    ? null
                    : withoutTypeAnnotations(wildcardType.getSuperBound());
            return types.getWildcardType(extendsBound, superBound);
        }
        return type;
    }

    private ExecutableType executableType(final DeclaredType containingType,
                                          final ExecutableElement method) {
        try {
            return (ExecutableType) types.asMemberOf(containingType, method);
        } catch (final IllegalArgumentException e) {
            return (ExecutableType) method.asType();
        }
    }

    private static InvalidSelectResultMappingException mappingException(final String message,
                                                                         final Object... args) {
        return new InvalidSelectResultMappingException(String.format(message, args));
    }

    private String builderSetterName(final FieldMapping property,
                                     final BuilderStrategyInfo builderInfo) {
        if (nonNull(property.explicitBuilderMethod()) && !property.explicitBuilderMethod().isBlank()) {
            return property.explicitBuilderMethod();
        }
        if (builderInfo.setterPrefix().isEmpty()) {
            return property.name() + builderInfo.setterSuffix();
        }
        return builderInfo.setterPrefix()
                + capitalize(property.name())
                + builderInfo.setterSuffix();
    }

    private static String capitalize(final String value) {
        return value.substring(0, 1).toUpperCase() + value.substring(1);
    }

    public record BuilderResolution(
            BuilderStrategyInfo info,
            List<SelectReturnStrategy<?>> strategies
    ) {
    }

    private record FieldMapping(
            String name,
            TypeMirror type,
            ParamKind paramKind,
            TypeMirror genericType,
            String customReturnType,
            @Nullable String explicitBuilderMethod,
            SetterStrategy strategy
    ) {
    }
}

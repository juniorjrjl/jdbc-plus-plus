package br.com.jdbcpp.processor.service.method;

import br.com.jdbcpp.processor.dto.result.SelectReturnStrategy;
import br.com.jdbcpp.processor.exception.InvalidSelectResultMappingException;

import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Types;
import java.util.List;

public final class BuildStaticFactoryStrategy {

    private final Types types;
    private final BuildConstructorStrategy buildConstructorStrategy;

    public BuildStaticFactoryStrategy(final Types types,
                                      final BuildConstructorStrategy buildConstructorStrategy) {
        this.types = types;
        this.buildConstructorStrategy = buildConstructorStrategy;
    }

    public List<SelectReturnStrategy<?>> generateStrategyInfo(final TypeMirror typeMirror,
                                                              final String factoryMethodName,
                                                              final String methodName)
            throws InvalidSelectResultMappingException {
        final var typeElement = ((TypeElement) types.asElement(typeMirror));
        final var candidates = typeElement.getEnclosedElements().stream()
                .filter(e -> e.getKind() == ElementKind.METHOD)
                .filter(e -> e.getSimpleName().toString().equals(factoryMethodName))
                .map(e -> (ExecutableElement) e)
                .toList();

        if (candidates.isEmpty()) {
            final var message = String.format(
                    "For use static factory strategy with method %s, a class %s must have a public static factory method named %s with parameters",
                    methodName,
                    typeElement.getQualifiedName(),
                    factoryMethodName
            );
            throw new InvalidSelectResultMappingException(message);
        }

        if (candidates.size() > 1) {
            final var message = String.format(
                    "For use static factory strategy with method %s, a class %s must have only one static factory method named %s",
                    methodName,
                    typeElement.getQualifiedName(),
                    factoryMethodName
            );
            throw new InvalidSelectResultMappingException(message);
        }

        final var factoryMethod = candidates.getFirst();
        if (!factoryMethod.getModifiers().contains(Modifier.PUBLIC)
                || !factoryMethod.getModifiers().contains(Modifier.STATIC)
                || factoryMethod.getModifiers().contains(Modifier.ABSTRACT)) {
            final var message = String.format(
                    "For use static factory strategy with method %s, the factory method %s in class %s must be public static and non-abstract",
                    methodName,
                    factoryMethodName,
                    typeElement.getQualifiedName()
            );
            throw new InvalidSelectResultMappingException(message);
        }

        if (!types.isAssignable(factoryMethod.getReturnType(), typeMirror)) {
            final var message = String.format(
                    "For use static factory strategy with method %s, the factory method %s in class %s must return %s",
                    methodName,
                    factoryMethodName,
                    typeElement.getQualifiedName(),
                    typeMirror
            );
            throw new InvalidSelectResultMappingException(message);
        }

        if (factoryMethod.getParameters().isEmpty()) {
            final var message = String.format(
                    "For use static factory strategy with method %s, the factory method %s in class %s must have at least one parameter",
                    methodName,
                    factoryMethodName,
                    typeElement.getQualifiedName()
            );
            throw new InvalidSelectResultMappingException(message);
        }

        return buildConstructorStrategy.generateParameterStrategies(factoryMethod.getParameters());
    }

}

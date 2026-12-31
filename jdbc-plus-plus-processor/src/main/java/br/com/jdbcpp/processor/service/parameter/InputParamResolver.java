package br.com.jdbcpp.processor.service.parameter;

import br.com.jdbcpp.api.input.InputParam;
import br.com.jdbcpp.processor.exception.InvalidInputParamException;
import br.com.jdbcpp.processor.util.StringUtil;
import br.com.jdbcpp.processor.util.TypeUtil;
import org.jspecify.annotations.Nullable;

import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;

import static java.util.Objects.isNull;

public final class InputParamResolver {

    private final Types types;
    private final Elements elements;
    private final TypeUtil typeUtil;

    public InputParamResolver(final Types types,
                              final Elements elements,
                              final TypeUtil typeUtil) {
        this.types = types;
        this.elements = elements;
        this.typeUtil = typeUtil;
    }

    public record EnumMethod(String name, TypeMirror returnType) {
    }

    @Nullable
    public EnumMethod resolveEnumMethod(final VariableElement param,
                                        final InputParam inputParam,
                                        @Nullable final Element errorElement)
            throws InvalidInputParamException {
        if (!typeUtil.isEnum(param.asType())) {
            return null;
        }

        final var enumType = (TypeElement) types.asElement(param.asType());
        final var enumMethod = ElementFilter.methodsIn(elements.getAllMembers(enumType)).stream()
                .filter(m -> m.getSimpleName().contentEquals(inputParam.enumMethodValue()))
                .findFirst();
        if (enumMethod.isEmpty()) {
            final var message = String.format(
                    "An enum %s does not contains method %s",
                    enumType.getQualifiedName(),
                    inputParam.enumMethodValue()
            );
            if (isNull(errorElement)) {
                throw new InvalidInputParamException(message);
            }
            throw new InvalidInputParamException(message, errorElement);
        }

        return new EnumMethod(inputParam.enumMethodValue(), enumMethod.get().getReturnType());
    }

    public String defaultQueryParamName(final String paramName) {
        return StringUtil.camelToSnakeCase(paramName);
    }

    public String queryParamName(final String paramName, final InputParam inputParam) {
        return inputParam.statementField().isBlank() ?
                defaultQueryParamName(paramName) :
                inputParam.statementField();
    }

}

package br.com.jdbcpp.processor.service.parameter;

import br.com.jdbcpp.api.input.InputParam;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import br.com.jdbcpp.processor.exception.InvalidInputParamException;
import br.com.jdbcpp.processor.util.ArrayUtil;
import br.com.jdbcpp.processor.util.CollectionUtil;
import br.com.jdbcpp.processor.util.TypeUtil;
import org.jspecify.annotations.Nullable;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;
import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

public final class SimpleParamInfoFactory {

    private final InputParamResolver inputParamResolver;
    private final ArrayUtil arrayUtil;
    private final CollectionUtil collectionUtil;
    private final TypeUtil typeUtil;

    public SimpleParamInfoFactory(final InputParamResolver inputParamResolver,
                                  final ArrayUtil arrayUtil,
                                  final CollectionUtil collectionUtil,
                                  final TypeUtil typeUtil) {
        this.inputParamResolver = inputParamResolver;
        this.arrayUtil = arrayUtil;
        this.collectionUtil = collectionUtil;
        this.typeUtil = typeUtil;
    }

    public List<ParamInfo> create(final ExecutableElement method) throws InvalidInputParamException {
        final List<? extends VariableElement> params = method.getParameters();
        final List<ParamInfo> paramInfos = new ArrayList<>();
        for (final var param : params) {
            final var collectionType = collectionUtil.getCollectionElementType(param.asType());
            final var arrayType = arrayUtil.getArrayElementType(param.asType());
            if (nonNull(collectionType)) {
                paramInfos.add(buildSimpleParamInfo(method, param, collectionType));
            } else if (nonNull(arrayType)) {
                paramInfos.add(buildSimpleParamInfo(method, param, arrayType));
            } else {
                paramInfos.add(buildSimpleParamInfo(method, param, null));
            }
        }
        return paramInfos;
    }

    private ParamInfo buildSimpleParamInfo(final ExecutableElement method,
                                           final VariableElement param,
                                           @Nullable
                                           final TypeMirror collectionType)
            throws InvalidInputParamException {
        final var paramName = param.getSimpleName().toString();
        final var simpleParamInfoBuilder = SimpleParamInfo.builder()
                .withName(paramName)
                .withType(param.asType())
                .withCustomEnum(typeUtil.isEnum(param.asType()))
                .withContainerType(collectionType);

        final var inputParam = param.getAnnotation(InputParam.class);
        if (isNull(inputParam)) {
            return simpleParamInfoBuilder
                    .withQueryParamName(inputParamResolver.defaultQueryParamName(paramName))
                    .withConvertMethod(paramName)
                    .build();
        }

        final var enumMethod = inputParamResolver.resolveEnumMethod(param, inputParam, method);
        final String convertMethod;
        if (nonNull(enumMethod)) {
            convertMethod = paramName + "." + enumMethod.name() + "()";
        } else {
            convertMethod = inputParam.value().isBlank() ? paramName : inputParam.value();
        }

        return simpleParamInfoBuilder
                .withQueryParamName(inputParamResolver.queryParamName(paramName, inputParam))
                .withConvertMethod(convertMethod)
                .withIgnore(inputParam.ignore())
                .withEnumMethodType(isNull(enumMethod) ? null : enumMethod.returnType())
                .withCustomType(inputParam.typeCustomize().getType())
                .build();
    }

}

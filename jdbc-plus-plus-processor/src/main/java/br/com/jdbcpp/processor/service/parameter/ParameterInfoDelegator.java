package br.com.jdbcpp.processor.service.parameter;

import br.com.jdbcpp.api.input.InputParam;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.exception.InvalidInputParamException;
import br.com.jdbcpp.processor.util.ArrayUtil;
import br.com.jdbcpp.processor.util.CollectionUtil;
import br.com.jdbcpp.processor.util.TypeUtil;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.VariableElement;
import java.util.Collections;
import java.util.List;

import static java.util.Objects.nonNull;

public final class ParameterInfoDelegator {

    private final SimpleParamInfoFactory simpleParamInfoFactory;
    private final ClassParamInfoFactory classParamInfoFactory;
    private final ArrayUtil arrayUtil;
    private final CollectionUtil collectionUtil;
    private final TypeUtil typeUtil;

    public ParameterInfoDelegator(final SimpleParamInfoFactory simpleParamInfoFactory,
                                  final ClassParamInfoFactory classParamInfoFactory,
                                  final ArrayUtil arrayUtil,
                                  final CollectionUtil collectionUtil,
                                  final TypeUtil typeUtil) {
        this.simpleParamInfoFactory = simpleParamInfoFactory;
        this.classParamInfoFactory = classParamInfoFactory;
        this.arrayUtil = arrayUtil;
        this.collectionUtil = collectionUtil;
        this.typeUtil = typeUtil;
    }

    public List<ParamInfo> create(final ExecutableElement method) throws InvalidInputParamException {
        final var methodName = method.getSimpleName().toString();
        final List<? extends VariableElement> params = method.getParameters();
        if (params.isEmpty()) {
            return Collections.emptyList();
        }

        VariableElement classParam = null;
        for (final var param : params) {
            if (!isClassParameter(param)) {
                continue;
            }
            if (nonNull(classParam)) {
                throw invalidParamsException(methodName, method);
            }
            classParam = param;
        }

        if (nonNull(classParam)) {
            if (params.size() > 1) {
                throw invalidParamsException(methodName, method);
            }
            return classParamInfoFactory.create(classParam);
        }

        if (hasIgnoredSimpleParam(params)) {
            final var message = String.format(
                    "Invalid configuration in method '%s': The '@InputParam(ignore = true)' annotation " +
                            "can only be used on class properties, not on direct method parameters.",
                    methodName
            );
            throw new InvalidInputParamException(message, method);
        }

        return simpleParamInfoFactory.create(method);
    }

    private boolean isClassParameter(final VariableElement param) {
        final var type = param.asType();
        if (arrayUtil.isArray(type)) {
            return arrayUtil.isArrayOfClass(type);
        }
        if (collectionUtil.isCollectionType(type)) {
            return typeUtil.isCollectionOfClass(type);
        }
        return typeUtil.isNotSimpleType(type);
    }

    private static InvalidInputParamException invalidParamsException(final String methodName,
                                                                     final ExecutableElement method) {
        final var message = String.format(
                "A method %s must receive 1 class param or many simple type params",
                methodName
        );
        return new InvalidInputParamException(message, method);
    }

    private static boolean hasIgnoredSimpleParam(final List<? extends VariableElement> params) {
        for (final var param : params) {
            final var inputParam = param.getAnnotation(InputParam.class);
            if (nonNull(inputParam) && inputParam.ignore()) {
                return true;
            }
        }
        return false;
    }

}

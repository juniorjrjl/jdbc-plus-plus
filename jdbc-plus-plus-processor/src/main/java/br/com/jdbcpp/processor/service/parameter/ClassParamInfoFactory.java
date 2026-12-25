package br.com.jdbcpp.processor.service.parameter;

import br.com.jdbcpp.api.input.InputParam;
import br.com.jdbcpp.processor.dto.parameter.ClassParamInfo;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import br.com.jdbcpp.processor.exception.InvalidInputParamException;
import br.com.jdbcpp.processor.util.ArrayUtil;
import br.com.jdbcpp.processor.util.CollectionUtil;
import br.com.jdbcpp.processor.util.TypeUtil;
import org.jspecify.annotations.Nullable;

import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Types;
import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

public class ClassParamInfoFactory {

    private final Types types;
    private final InputParamResolver inputParamResolver;
    private final ArrayUtil arrayUtil;
    private final CollectionUtil collectionUtil;
    private final TypeUtil typeUtil;

    public ClassParamInfoFactory(final Types types,
                                 final InputParamResolver inputParamResolver,
                                 final ArrayUtil arrayUtil,
                                 final CollectionUtil collectionUtil,
                                 final TypeUtil typeUtil) {
        this.types = types;
        this.inputParamResolver = inputParamResolver;
        this.arrayUtil = arrayUtil;
        this.collectionUtil = collectionUtil;
        this.typeUtil = typeUtil;
    }

    public List<ParamInfo> create(final VariableElement param) throws InvalidInputParamException {
        final var paramName = param.getSimpleName().toString();
        final var paramTypeMirror = param.asType();
        final var paramInfo = buildClass(paramTypeMirror, paramName, null);
        return List.of(paramInfo);
    }

    private ParamInfo buildClass(final TypeMirror paramTypeMirror,
                                 final String paramName,
                                 @Nullable
                                 final TypeMirror parentTypeMirror) throws InvalidInputParamException {
        final var collectionType = collectionUtil.getCollectionElementType(paramTypeMirror);
        final var arrayType = arrayUtil.getArrayElementType(paramTypeMirror);
        final var classParamInfoBuilder = ClassParamInfo.builder()
                .withName(paramName)
                .withType(paramTypeMirror)
                .withRecordClass(typeUtil.isRecord(paramTypeMirror));
        if (nonNull(collectionType)) {
            final TypeElement typeElement = (TypeElement) types.asElement(collectionType);
            final List<ParamInfo> nestedProperties = extractFieldsFromType(typeElement);
            classParamInfoBuilder.withContainerType(collectionType)
                    .withNestedProperties(nestedProperties);
        } else if (nonNull(arrayType)) {
            final TypeElement typeElement = (TypeElement) types.asElement(arrayType);
            final List<ParamInfo> nestedProperties = extractFieldsFromType(typeElement);
            classParamInfoBuilder.withContainerType(arrayType)
                    .withNestedProperties(nestedProperties);
        } else {
            final TypeElement typeElement = (TypeElement) types.asElement(paramTypeMirror);
            final List<ParamInfo> nestedProperties = extractFieldsFromType(typeElement);
            classParamInfoBuilder.withNestedProperties(nestedProperties);
        }
        final var convertMethod = isNull(parentTypeMirror) ?
                paramName :
                findMethod(parentTypeMirror, paramName, paramTypeMirror);

        return classParamInfoBuilder
                .withConvertMethod(convertMethod)
                .build();
    }

    private List<ParamInfo> extractFieldsFromType(final TypeElement typeElement) throws InvalidInputParamException {
        final var fields = typeElement.getEnclosedElements()
                .stream()
                .filter(element -> element.getKind() == ElementKind.FIELD)
                .map(VariableElement.class::cast)
                .filter(field -> field.getModifiers().contains(Modifier.PRIVATE))
                .filter(field -> !field.getModifiers().contains(Modifier.STATIC))
                .toList();

        final List<ParamInfo> paramInfos = new ArrayList<>();
        for (final var field : fields) {
            final var collectionType = collectionUtil.getCollectionElementType(field.asType());
            final var arrayType = arrayUtil.getArrayElementType(field.asType());
            final ParamInfo paramInfo;
            if (nonNull(collectionType)) {
                paramInfo = buildContainerInfo(field, collectionType, typeElement.asType());
            } else if (nonNull(arrayType)) {
                paramInfo = buildContainerInfo(field, arrayType, typeElement.asType());
            } else {
                paramInfo = buildSimpleParamInfo(field, null, typeElement.asType());
            }
            paramInfos.add(paramInfo);
        }
        return paramInfos;
    }

    private ParamInfo buildContainerInfo(final VariableElement field,
                                         final TypeMirror collectionType,
                                         final TypeMirror parentType) throws InvalidInputParamException {
        if (typeUtil.isSimpleType(collectionType)) {
            return buildSimpleParamInfo(field, collectionType, parentType);
        } else {
            return buildClass(collectionType, field.getSimpleName().toString(), parentType);
        }
    }

    private ParamInfo buildSimpleParamInfo(final VariableElement param,
                                           @Nullable
                                           final TypeMirror collectionType,
                                           final TypeMirror parentType) throws InvalidInputParamException {
        final var paramName = param.getSimpleName().toString();
        final var simpleParamInfoBuilder = SimpleParamInfo.builder()
                .withName(paramName)
                .withType(param.asType())
                .withCustomEnum(typeUtil.isEnum(param.asType()))
                .withContainerType(collectionType);

        final var inputParam = param.getAnnotation(InputParam.class);
        if (inputParam == null) {
            return simpleParamInfoBuilder
                    .withQueryParamName(inputParamResolver.defaultQueryParamName(paramName))
                    .withConvertMethod(findMethod(parentType, paramName, param.asType()))
                    .build();
        }

        final var enumMethod = inputParamResolver.resolveEnumMethod(param, inputParam, null);
        final var accessor = inputParam.value().isBlank() ?
                findMethod(parentType, paramName, param.asType()) :
                inputParam.value();
        final var convertMethod = enumMethod == null ?
                accessor :
                accessor + "()." + enumMethod.name();

        return simpleParamInfoBuilder
                .withQueryParamName(inputParamResolver.queryParamName(paramName, inputParam))
                .withConvertMethod(convertMethod)
                .withIgnore(inputParam.ignore())
                .withEnumMethodType(enumMethod == null ? null : enumMethod.returnType())
                .withCustomType(inputParam.typeCustomize().getType())
                .build();
    }

    public String findMethod(final TypeMirror typeMirror,
                             final String propertyName,
                             final TypeMirror expectedReturnType) throws InvalidInputParamException {

        final var typeElement = (TypeElement) types.asElement(typeMirror);

        final var methods = typeElement.getEnclosedElements()
                .stream()
                .filter(e -> e.getKind() == ElementKind.METHOD)
                .map(ExecutableElement.class::cast)
                .filter(m -> m.getParameters().isEmpty())
                .filter(m -> types.isSameType(m.getReturnType(), expectedReturnType))
                .toList();

        ExecutableElement recordMatch = null;
        ExecutableElement javaBeanMatch = null;
        ExecutableElement endsWithMatch = null;
        final var capitalizedProperty = propertyName.substring(0, 1).toUpperCase() + propertyName.substring(1);
        for (final var method : methods) {
            final var methodName = method.getSimpleName().toString();
            final var javaBeanGet = "get" + capitalizedProperty;
            final var javaBeanIs = "is" + capitalizedProperty;

            if (methodName.equalsIgnoreCase(propertyName)) {
                recordMatch = method;
                break;
            }

            if (methodName.equals(javaBeanGet) ||
                    methodName.equals(javaBeanIs) ||
                    methodName.equalsIgnoreCase("get" + propertyName)) {
                javaBeanMatch = method;
            }

            if (methodName.toLowerCase().endsWith(propertyName.toLowerCase())) {
                endsWithMatch = method;
            }
        }

        if (nonNull(recordMatch)) {
            return recordMatch.getSimpleName().toString();
        }
        if (nonNull(javaBeanMatch)) {
            return javaBeanMatch.getSimpleName().toString();
        }
        if (nonNull(endsWithMatch)) {
            return endsWithMatch.getSimpleName().toString();
        }

        final var message = String.format(
                "A class %s has none valid public method to access property %s",
                typeElement.getQualifiedName(),
                propertyName
        );
        throw new InvalidInputParamException(message);
    }

}

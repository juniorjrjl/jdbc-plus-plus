package br.com.jdbcpp.processor.service.method;

import br.com.jdbcpp.processor.dto.ParamKind;
import br.com.jdbcpp.processor.util.CollectionUtil;
import br.com.jdbcpp.processor.util.TypeUtil;

import javax.lang.model.type.TypeMirror;

import static br.com.jdbcpp.processor.dto.ParamKind.COLLECTION_JAVA_TYPE;
import static br.com.jdbcpp.processor.dto.ParamKind.COLLECTION_NESTED;
import static br.com.jdbcpp.processor.dto.ParamKind.JAVA_TYPE;
import static br.com.jdbcpp.processor.dto.ParamKind.NESTED_OBJECT;
import static java.util.Objects.nonNull;

final class PropertyTypeSupport {

    private final TypeUtil typeUtil;
    private final CollectionUtil collectionUtil;

    PropertyTypeSupport(final TypeUtil typeUtil, final CollectionUtil collectionUtil) {
        this.typeUtil = typeUtil;
        this.collectionUtil = collectionUtil;
    }

    ParamKind determineParamKind(final TypeMirror type) {
        if (collectionUtil.isCollectionType(type)) {
            final var elementType = collectionUtil.getCollectionElementType(type);
            if (nonNull(elementType) && typeUtil.isNestedObjectType(elementType)) {
                return COLLECTION_NESTED;
            }
            return COLLECTION_JAVA_TYPE;
        }
        if (typeUtil.isNestedObjectType(type)) {
            return NESTED_OBJECT;
        }
        return JAVA_TYPE;
    }

}

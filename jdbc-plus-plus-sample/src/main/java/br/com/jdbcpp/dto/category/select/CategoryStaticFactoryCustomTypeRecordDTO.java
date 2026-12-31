package br.com.jdbcpp.dto.category.select;

import br.com.jdbcpp.api.JDBCITypeConverterEnum;
import br.com.jdbcpp.api.output.PropStrategy;

import java.time.OffsetDateTime;

public record CategoryStaticFactoryCustomTypeRecordDTO(
        String id,
        String name,
        Long priority,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    public static CategoryStaticFactoryCustomTypeRecordDTO from(
            @PropStrategy(typeCustomize = JDBCITypeConverterEnum.STRING) final String id,
            final String name,
            final Long priority,
            final OffsetDateTime createdAt,
            final OffsetDateTime updatedAt) {
        return new CategoryStaticFactoryCustomTypeRecordDTO(id, name, priority, createdAt, updatedAt);
    }

}

package br.com.jdbcpp.dto.category.select;

import br.com.jdbcpp.api.JDBCITypeConverterEnum;
import br.com.jdbcpp.api.output.PropStrategy;

import java.time.OffsetDateTime;

public record CategoryCustomTypeRecordDTO(
        @PropStrategy(typeCustomize = JDBCITypeConverterEnum.STRING) String id,
        String name,
        Long priority,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}

package br.com.jdbcpp.dto.category.select;

import java.time.OffsetDateTime;

public record CategorySelectRecordDTO(
        long id,
        String name,
        Long priority,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}

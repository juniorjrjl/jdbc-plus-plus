package br.com.jdbcpp.dto.category.select;

import java.time.OffsetDateTime;

public record CategoryStaticFactoryRecordDTO(
        long id,
        String name,
        Long priority,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    public static CategoryStaticFactoryRecordDTO from(final long id,
                                                      final String name,
                                                      final Long priority,
                                                      final OffsetDateTime createdAt,
                                                      final OffsetDateTime updatedAt) {
        return new CategoryStaticFactoryRecordDTO(id, name, priority, createdAt, updatedAt);
    }

}

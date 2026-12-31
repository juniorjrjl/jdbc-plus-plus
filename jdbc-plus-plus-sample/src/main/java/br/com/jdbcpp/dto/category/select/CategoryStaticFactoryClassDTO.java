package br.com.jdbcpp.dto.category.select;

import java.time.OffsetDateTime;

public class CategoryStaticFactoryClassDTO {

    private final long id;
    private final String name;
    private final Long priority;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    private CategoryStaticFactoryClassDTO(final long id,
                                          final String name,
                                          final Long priority,
                                          final OffsetDateTime createdAt,
                                          final OffsetDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.priority = priority;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static CategoryStaticFactoryClassDTO of(final long id,
                                                   final String name,
                                                   final Long priority,
                                                   final OffsetDateTime createdAt,
                                                   final OffsetDateTime updatedAt) {
        return new CategoryStaticFactoryClassDTO(id, name, priority, createdAt, updatedAt);
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Long getPriority() {
        return priority;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

}

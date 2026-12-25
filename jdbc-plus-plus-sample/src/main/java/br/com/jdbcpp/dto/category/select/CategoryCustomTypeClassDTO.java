package br.com.jdbcpp.dto.category.select;

import br.com.jdbcpp.api.JDBCITypeConverterEnum;
import br.com.jdbcpp.api.output.PropStrategy;

import java.time.OffsetDateTime;

public class CategoryCustomTypeClassDTO {

    @PropStrategy(typeCustomize = JDBCITypeConverterEnum.STRING)
    private String id;
    @PropStrategy
    private String name;
    @PropStrategy
    private Long priority;
    @PropStrategy
    private OffsetDateTime createdAt;
    @PropStrategy
    private OffsetDateTime updatedAt;

    public String getId() {
        return id;
    }

    public void setId(final String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(final String name) {
        this.name = name;
    }

    public Long getPriority() {
        return priority;
    }

    public void setPriority(final Long priority) {
        this.priority = priority;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(final OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(final OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}

package br.com.jdbcpp.dto.category.select;

import br.com.jdbcpp.api.output.PropStrategy;

import java.time.OffsetDateTime;

public class CategorySelectClassDTO {

    @PropStrategy
    private long id;
    @PropStrategy
    private String name;
    @PropStrategy
    private Long priority;
    @PropStrategy
    private OffsetDateTime createdAt;
    @PropStrategy
    private OffsetDateTime updatedAt;

    public long getId() {
        return id;
    }

    public void setId(final long id) {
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

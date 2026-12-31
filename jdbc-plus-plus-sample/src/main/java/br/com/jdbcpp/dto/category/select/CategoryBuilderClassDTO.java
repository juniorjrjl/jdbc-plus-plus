package br.com.jdbcpp.dto.category.select;

import java.time.OffsetDateTime;

public class CategoryBuilderClassDTO {

    private final long id;
    private final String name;
    private final Long priority;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    private CategoryBuilderClassDTO(final Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.priority = builder.priority;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public static Builder builder() {
        return new Builder();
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

    public static class Builder {

        private long id;
        private String name;
        private Long priority;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;

        private Builder() {
        }

        public Builder id(final long id) {
            this.id = id;
            return this;
        }

        public Builder name(final String name) {
            this.name = name;
            return this;
        }

        public Builder priority(final Long priority) {
            this.priority = priority;
            return this;
        }

        public Builder createdAt(final OffsetDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(final OffsetDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public CategoryBuilderClassDTO build() {
            return new CategoryBuilderClassDTO(this);
        }
    }
}

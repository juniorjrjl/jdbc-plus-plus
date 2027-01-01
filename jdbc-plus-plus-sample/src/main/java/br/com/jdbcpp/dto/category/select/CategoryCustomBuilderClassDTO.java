package br.com.jdbcpp.dto.category.select;

import br.com.jdbcpp.api.output.PropStrategy;

import java.time.OffsetDateTime;

public class CategoryCustomBuilderClassDTO {

    private final long id;
    private final String name;
    private final Long priority;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;
    private final String ignored = "not-mapped";

    private CategoryCustomBuilderClassDTO(final CustomBuilder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.priority = builder.priority;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public static CustomBuilder newBuilder() {
        return new CustomBuilder();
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

    public String getIgnored() {
        return ignored;
    }

    public static class CustomBuilder {

        private long id;
        @PropStrategy(value = "customName")
        private String name;
        private Long priority;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;
        @PropStrategy(ignore = true)
        private String ignored;

        private CustomBuilder() {
        }

        public CustomBuilder withIdValue(final long id) {
            this.id = id;
            return this;
        }

        public CustomBuilder customName(final String name) {
            this.name = name;
            return this;
        }

        public CustomBuilder withPriorityValue(final Long priority) {
            this.priority = priority;
            return this;
        }

        public CustomBuilder withCreatedAtValue(final OffsetDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public CustomBuilder withUpdatedAtValue(final OffsetDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public CategoryCustomBuilderClassDTO create() {
            return new CategoryCustomBuilderClassDTO(this);
        }
    }
}

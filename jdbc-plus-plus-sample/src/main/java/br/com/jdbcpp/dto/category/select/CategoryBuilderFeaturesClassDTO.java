package br.com.jdbcpp.dto.category.select;

import br.com.jdbcpp.api.JDBCITypeConverterEnum;
import br.com.jdbcpp.api.output.PropStrategy;

import java.time.OffsetDateTime;

public class CategoryBuilderFeaturesClassDTO {

    private final long id;
    private final String name;
    private final String priorityText;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;
    private final String internalState;

    private CategoryBuilderFeaturesClassDTO(final Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.priorityText = (String) builder.priority;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
        this.internalState = builder.internalState;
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

    public String getPriorityText() {
        return priorityText;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getInternalState() {
        return internalState;
    }

    public static class Builder {

        @PropStrategy(resultSetIndex = 5)
        private OffsetDateTime updatedAt;
        @PropStrategy(resultSetIndex = 3, value = "withPriority", typeCustomize = JDBCITypeConverterEnum.STRING)
        private Object priority;
        @PropStrategy(ignore = true)
        private String internalState = "builder-internal";
        @PropStrategy(resultSetIndex = 1, value = "withId")
        private long id;
        @PropStrategy(resultSetIndex = 2)
        private String name;
        @PropStrategy(resultSetIndex = 4)
        private OffsetDateTime createdAt;

        private Builder() {
        }

        public Builder withId(final long id) {
            this.id = id;
            return this;
        }

        public Builder name(final String name) {
            this.name = name;
            return this;
        }

        public Builder withPriority(final Object priority) {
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

        public CategoryBuilderFeaturesClassDTO build() {
            return new CategoryBuilderFeaturesClassDTO(this);
        }
    }
}

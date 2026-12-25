package br.com.jdbcpp.dto.category.insert;

import br.com.jdbcpp.api.JDBCITypeConverterEnum;
import br.com.jdbcpp.api.input.InputParam;

public class CategoryInputTypeCustomizeDTO {

    private String name;

    @InputParam(typeCustomize = JDBCITypeConverterEnum.LONG)
    private Long priority;

    public CategoryInputTypeCustomizeDTO() {
    }

    public CategoryInputTypeCustomizeDTO(final String name, final Long priority) {
        this.name = name;
        this.priority = priority;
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
}

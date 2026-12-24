package br.com.jdbcpp.dto.category.select;

import br.com.jdbcpp.api.input.InputParam;

public class CategoryFilterMappedClass {

    private final Long id;
    @InputParam(statementField = "category_name")
    private final String name;
    @InputParam(ignore = true)
    private final String ignored;

    public CategoryFilterMappedClass(final Long id,
                                     final String name,
                                     final String ignored) {
        this.id = id;
        this.name = name;
        this.ignored = ignored;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getIgnored() {
        return ignored;
    }

}

package br.com.jdbcpp.dto.category.select;

public class CategoryFilterClass {

    private final Long id;
    private final String name;

    public CategoryFilterClass(final Long id, final String name) {
        this.id = id;
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

}

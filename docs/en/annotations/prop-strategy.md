# `@PropStrategy`

English | [Português - Brasil](../../pt-BR/annotations/prop-strategy.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.output.PropStrategy` configures how a result class is populated from a `@Query` result set. It maps fields, constructor parameters, factory parameters, or builder properties to result columns and selects custom setter/builder setter names, ignored properties, column indexes, and a result-type override.

- `@Retention(SOURCE)`
- `@Target({PARAMETER, FIELD})`

## Attributes

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `String` | `""` | Custom setter method name for `SETTER` mapping, or exact builder setter name for `BUILDER` mapping. When blank for `SETTER`, the processor uses `set<Field>` or a fallback method named like the field; when blank for `BUILDER`, the builder prefix/suffix convention applies. Not used for constructor or static factory mapping. |
| `resultSetIndex` | `int` | `-1` | 1-based result set column index. `-1` (or any omitted index when index mode is not active) selects name-based access. |
| `ignore` | `boolean` | `false` | Excludes the field from result mapping. Must still be placed on the field for the processor to skip it. |
| `typeCustomize` | `JDBCITypeConverterEnum` | `NONE` | Overrides the `ResultSet` getter used to read this property. The enum's type string selects the getter (for example `STRING` generates `getString`). Applies to `SETTER`, `BUILDER`, `CONSTRUCTOR`, and `STATIC_FACTORY` mapping. `NONE` uses the getter selected from the declared result field, builder field, constructor parameter, or factory parameter type. |

## Where it applies

### Setter mapping (classes)

`@ResultBuildStrategy(SETTER)` is the default for a class `@Query` result. Every field declared directly in the result class must be annotated with `@PropStrategy`, including ignored fields.

- The class needs a no-argument constructor.
- Non-ignored fields need a public setter declared in the result class.
- If `value` is non-blank, the generated code calls that method name with the mapped column value. The processor does not validate the method's parameter type at processing time; generated source compilation enforces the signature.
- If `value` is blank, the processor looks for:
  1. a public method named `set<FieldName>` with one parameter of exactly the field type;
  2. otherwise a public method named exactly `<fieldName>` with one parameter of exactly the field type.
- Without a matching setter, processing fails with a message telling you to create a setter or configure `@PropStrategy`.
- Missing `@PropStrategy` on any declared field fails processing with `"@PropStrategy annotation must not be null"`.

### Builder mapping (`BUILDER`)

`BUILDER` maps columns to a builder API configured with [`@ResultBuildStrategy`](result-build-strategy.md). `@PropStrategy` is optional on the declared instance fields of the builder type; when the annotation is omitted, the processor derives the builder setter from the builder field name and the configured prefix/suffix convention. Result-class fields are not inspected for builder mapping and there is no fallback to annotations on result-class fields.

- `ignore = true` skips the builder field from builder mapping; internal builder fields must be ignored explicitly.
- A non-blank `value` specifies the exact builder setter method name and overrides the prefix/suffix convention.
- `resultSetIndex` participates in index-mode selection with the same rules as setter mapping, except builder fields without `@PropStrategy` are still mapped and simply count as using name mode.
- `typeCustomize` overrides the `ResultSet` getter for the mapped builder field.
- Missing `@PropStrategy` does **not** fail processing for builder mapping.
- Builder fields do not need to correspond to result-class fields; only declared non-static fields of the builder are considered.

### Constructor mapping (records and `CONSTRUCTOR` classes)

`CONSTRUCTOR` maps columns to constructor parameters in declaration order, starting at column `1`. `@PropStrategy` is not required on constructor parameters; when present, only `typeCustomize` is used (to select the `ResultSet` getter). Other attributes are not used for constructor mapping. See [`@ResultBuildStrategy`](result-build-strategy.md).

### Static factory mapping (`STATIC_FACTORY`)

`STATIC_FACTORY` maps columns to the configured factory method's parameters in declaration order, starting at column `1`, using the same positional rules as `CONSTRUCTOR`. `@PropStrategy` is not required on factory parameters; when present, only `typeCustomize` is used to select the `ResultSet` getter. Other attributes are not used for factory mapping. See [`@ResultBuildStrategy`](result-build-strategy.md).

### Column name versus index mode

- **Name mode:** used when every declared field has `@PropStrategy` and at least one non-ignored field uses the default/omitted `resultSetIndex = -1`. All mapped fields then read columns by name; explicit indexes on other fields are ignored. Field names are converted from camelCase to snake_case (`createdAt` → `"created_at"`). Use SQL aliases when a column name does not match the field's snake_case name.
- **Index mode (setter):** active when every declared field has `@PropStrategy` and every non-ignored field has an explicit index other than `-1` (ignored fields may omit or use `-1`). The minimum index must be `1`, and the index set must cover a contiguous range from `1` through the maximum. Indexes are 1-based and validated only for range/coverage; duplicate indexes are not rejected by the processor, so avoid them.
- **Index mode (builder):** active when every non-ignored mapped builder field has an explicit index other than `-1`; missing `@PropStrategy` on a builder field counts as not using an index. Validation of the minimum, contiguity, and 1-based indexes follows the same rules as setter mode.
- Missing `@PropStrategy` on any declared field always fails processing for setter mapping (even if that field would be ignored), with `"@PropStrategy annotation must not be null"`. Builder mapping does not require the annotation.
- Index-mode errors are reported during processing, for example when the minimum is not `1` or when a sequence has gaps.

## Examples

Standard setters by column name:

```java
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

    public void setId(long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setPriority(Long priority) { this.priority = priority; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
```

Custom setter method:

```java
public class CategoryCustomSetterClassDTO {
    @PropStrategy(value = "changeId")
    private long id;

    public void changeId(final long id) {
        this.id = id;
    }
    // remaining fields annotated with @PropStrategy...
}
```

Index-based mapping:

```java
public class CategoryIndexedClassDTO {
    @PropStrategy(resultSetIndex = 1)
    private long id;
    @PropStrategy(resultSetIndex = 2)
    private String name;
    @PropStrategy(resultSetIndex = 3)
    private Long priority;
    @PropStrategy(resultSetIndex = 4)
    private OffsetDateTime createdAt;
    @PropStrategy(resultSetIndex = 5)
    private OffsetDateTime updatedAt;
    // setters...
}
```

Ignored field with custom setters and indexes:

```java
public class CategoryInsertedCustomSetterDTO {
    @PropStrategy(ignore = true)
    private Long id;
    @PropStrategy(resultSetIndex = 1, value = "changeName")
    private String name;
    @PropStrategy(resultSetIndex = 2, value = "changePriority")
    private int priority;
    @PropStrategy(resultSetIndex = 3, value = "changeCreatedAt")
    private OffsetDateTime createdAt;
    @PropStrategy(resultSetIndex = 4, value = "changeUpdatedAt")
    private OffsetDateTime updatedAt;

    public void changeName(String name) { this.name = name; }
    public void changePriority(int priority) { this.priority = priority; }
    public void changeCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public void changeUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
```

Builder mapping with annotations on builder fields:

```java
public class CategoryBuilderDTO {
    private long id;
    private String name;

    public static Builder builder() { ... }

    public static class Builder {
        @PropStrategy(resultSetIndex = 1)
        private long id;
        @PropStrategy(value = "customName", typeCustomize = JDBCITypeConverterEnum.STRING)
        private String name;
        @PropStrategy(ignore = true)
        private String internalState;

        public Builder id(long id) { ... }
        public Builder customName(String name) { ... }
        public CategoryBuilderDTO build() { ... }
    }
}
```

## Rules and limitations

- `@PropStrategy` is used only for `@Query` read mapping; it does not configure `@Command` write parameters or generated-key mapping.
- Fields inherited from a superclass are not scanned. `SETTER` mapping processes fields declared directly in the result class; `BUILDER` mapping processes declared non-static fields of the builder type.
- In name mode, a `getter` is not read from the result set by property accessor; mapping is driven by the field name and configured setter method.
- For `SETTER`, the processor does not validate custom setter existence/signature beyond method lookup for `value`; a wrong method signature surfaces as generated-source compilation failure. For `BUILDER`, the processor validates the builder setter method's visibility, arity, fluent return type, and parameter compatibility at processing time.
- **`typeCustomize` overrides getter selection only.** It selects the generated `ResultSet.get*` method for setter, builder (on builder fields), constructor, and static factory mapping; it does not convert the read value. The selected getter must return a type assignable to the setter, builder setter parameter, constructor parameter, or factory parameter, otherwise generated source compilation fails. `@FullColumnMap` bypasses this attribute; `@ColumnMapRange` custom segments use their mapper instead of the selected getter.
- Boxed getters such as `Integer`/`Long` use `ResultSet.getInt`/`getLong`, so JDBC null handling follows the primitive getter; verify null behavior for your driver.

## Related

- [`@Query`](query.md)
- [`@ResultBuildStrategy`](result-build-strategy.md)
- [`@ColumnMapRange`](column-map-range.md)
- [`@FullColumnMap`](full-column-map.md)
- [Type conversion](../features/type-conversion.md)

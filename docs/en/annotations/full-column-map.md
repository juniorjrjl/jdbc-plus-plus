# `@FullColumnMap`

English | [Português - Brasil](../../pt-BR/annotations/full-column-map.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.method.customize.FullColumnMap` delegates complete mapping of one result row or generated-key row to a custom DAO method. It bypasses built-in result mapping and is available on `@Query` and `@Command` methods.

- `@Retention(SOURCE)`
- `@Target(METHOD)`

## Attributes

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `String` | required | Name of a DAO mapper method that receives one `java.sql.ResultSet` and returns the mapped value. A blank name is rejected during processing. |

## Rules enforced by the processor

When `@FullColumnMap` is present, the processor validates the mapper method as follows:

- **Resolution:** finds a method named by `value` in the DAO type or its supertypes with exactly one parameter whose type is exactly `java.sql.ResultSet`. Missing or ambiguous methods fail processing.
- **Modifiers:** the method must be a concrete instance method (not `static`, not `private`, not `abstract`). It must be `public` or `protected`, or package-private when declared in the same package as the DAO type.
- **Throws:** only `java.sql.SQLException` (or subtypes), `RuntimeException` subtypes, or `Error` are allowed. Other checked exceptions fail processing.
- **Return type:** must be assignable (with primitive boxing/unboxing) to the expected result type:
  - for a single `@Query` result, the DAO method's declared return type;
  - for `Optional<T>` or a collection of `T`, the element type `T`;
  - for `@Command`, the DAO method's declared return type.
- **Conflicts:** `@FullColumnMap` cannot be combined with [`@ColumnMapRange`](column-map-range.md) or [`@ResultSetMap`](result-set-map.md); processing rejects the combination.

## Read mapping behavior (`@Query`)

- The generated implementation calls the mapper once per row with the result-set cursor on the current row: `mapper(rs)`.
- For a single result, it calls `rs.next()` first; if a row exists it returns the mapper result, otherwise it returns `null`.
- For `Optional<T>`, it returns `Optional.of(mapper(rs))` when a row exists, otherwise `Optional.empty()`.
- For a collection, it loops while `rs.next()` and adds each mapper result to the collection.
- The generated method owns the result set and closes it through try-with-resources. The mapper must read required columns from the current row, build the result, and **must not** call `next()` or close the result set.
- `@FullColumnMap` bypasses `@ResultBuildStrategy` and the built-in `@PropStrategy` mapping for the annotated method; `@ColumnMapRange` is rejected, not applied.

## Write mapping behavior (`@Command`)

For a `@Command` method with `@FullColumnMap`:

- `returnRowsAffected = true` is rejected during processing.
- A `void` return type is rejected during processing.
- The generated code runs `stmt.executeUpdate()`, opens `try (var generatedKeys = stmt.getGeneratedKeys())`, checks `generatedKeys.next()`, and if a row exists returns `mapper(generatedKeys)`.
- If no generated-key row exists, it throws `IllegalStateException("Generated keys not found")`.
- The mapper must read from the current generated-key row and must not close/advance the result set.
- The statement must be prepared with generated-key options for the driver to return keys. For INSERT, `@Command.returnedDataNameOrIndex` configures this when using `value` SQL. When using `statementFactory`, the factory must prepare the statement with key options. UPDATE/DELETE generators do not request generated-key columns.
- `@InputMap`/`@InputMapRange` and `statementFactory` are independent input-side customizations; `@FullColumnMap` affects output mapping only.

## Examples

### Single, Optional, and collection reads

From the sample `SelectCategoryGenerationDAO`:

```java
@DAO
public interface SelectCategoryGenerationDAO {
    @Query(value = """
            SELECT id, name, priority, created_at, updated_at
              FROM categories
             WHERE name = :name:
            """)
    @FullColumnMap("mapCategory")
    CategorySelectClassDTO findClassByNameWithFullColumnMap(final String name)
            throws SQLException;

    @Query(value = """
            SELECT id, name, priority, created_at, updated_at
              FROM categories
             WHERE name = :name:
            """)
    @FullColumnMap("mapCategory")
    Optional<CategorySelectClassDTO> findOptionalClassByNameWithFullColumnMap(
            final String name) throws SQLException;

    @Query(value = """
            SELECT id, name, priority, created_at, updated_at
              FROM categories
             ORDER BY id
            """)
    @FullColumnMap("mapCategory")
    List<CategorySelectClassDTO> findAllClassesWithFullColumnMap()
            throws SQLException;

    default CategorySelectClassDTO mapCategory(final ResultSet rs)
            throws SQLException {
        final var category = new CategorySelectClassDTO();
        category.setId(rs.getLong("id"));
        category.setName(rs.getString("name"));
        category.setPriority(rs.getLong("priority"));
        category.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        category.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return category;
    }
}
```

The same mapper works for a single result, `Optional`, and collection because the processor validates the mapper return against the element type for `Optional`/collection results.

### Generated-key write

From the sample `InsertCategoryDAO`:

```java
@DAO
public interface InsertCategoryDAO {
    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """, returnedDataNameOrIndex = "id")
    @FullColumnMap("mapGeneratedId")
    long insertFixDataReturnIdWithFullColumnMap(final String name,
                                                final OffsetDateTime createdAt,
                                                final OffsetDateTime updatedAt)
            throws SQLException;

    default long mapGeneratedId(final ResultSet rs) throws SQLException {
        return rs.getLong(1);
    }
}
```

Generated code calls `mapGeneratedId(generatedKeys)` after `generatedKeys.next()`.

### With a statement factory

`@FullColumnMap` composes with a statement factory because the factory handles input/SQL while the mapper handles result mapping:

```java
@Query(statementFactory = "buildFindOptionalClassByName")
@FullColumnMap("mapCategory")
Optional<CategorySelectClassDTO> findOptionalClassByNameWithFactory(
        final String name) throws SQLException;
```

## Details and limitations

- If the mapper returns `void`, processing fails only in the read validator (`@Query` void return) or write validator (write void with `@FullColumnMap`); always return the mapped value.
- The mapper is invoked once per included row; it should not advance the cursor or perform its own loop.
- For generated-key writes, absence of a generated-key row causes `IllegalStateException("Generated keys not found")`; the processor does not synthesize keys.
- `@FullColumnMap` bypasses built-in result mapping completely; don't expect `@PropStrategy`, `@ResultBuildStrategy`, or `typeCustomize` to influence the annotated method's result.
- The mapper return compatibility check applies boxing for primitive/boxed types; generated code still requires the mapper's actual return type to compile with the generated call/assignment.

## Related

- [`@Query`](query.md)
- [`@Command`](command.md)
- [`@ResultBuildStrategy`](result-build-strategy.md)
- [`@PropStrategy`](prop-strategy.md)
- [`@ColumnMapRange`](column-map-range.md)
- [`@ResultSetMap`](result-set-map.md)
- [Statement factory](../features/statement-factory.md)

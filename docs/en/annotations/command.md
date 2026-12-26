# `@Command`

English | [Português - Brasil](../../pt-BR/annotations/command.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.method.write.Command` marks a DAO method that executes a write operation (`INSERT`, `UPDATE`, or `DELETE`). It is applied to methods of a `@DAO` interface or abstract class.

- `@Retention(SOURCE)`
- `@Target(METHOD)`

The generated implementation obtains a `Connection` from the DAO's `DataSource`, prepares and executes the statement, optionally maps generated keys or rows affected, and closes all resources.

## Attributes

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `String` | `""` | SQL statement with JDBC++ named parameters (`:name:`, `:name++:`). Mutually exclusive with a non-blank `statementFactory`. |
| `statementFactory` | `String` | `""` | Name of a DAO method that builds and binds the `PreparedStatement`. Mutually exclusive with a non-blank `value`. Cannot be combined with `@InputMap` or `@InputMapRange`. |
| `commandType` | `CommandType` | `INSERT` | Operation type: `INSERT`, `UPDATE`, or `DELETE`. |
| `returnRowsAffected` | `boolean` | `false` | Return the number of affected rows. Requires return type `int`, `Integer`, `long`, or `Long`. |
| `returnedDataNameOrIndex` | `String[]` | `{}` | Generated-key column name(s) or index(es) passed to `prepareStatement` for INSERT methods. If all entries are numeric, generated code uses `new int[]{...}`; otherwise it uses `new String[]{...}`. (**IMPORTANT: check compatibility with the implementation used in your project**) |
| `packException` | `Class<? extends RuntimeException>` | `None.class` | Exception handling mode: `None.class` uses `throws SQLException`; a custom class requires a `Throwable` constructor and is instantiated in the generated catch block. |
| `typeCustomize` | `JDBCITypeConverterEnum` | `NONE` | Overrides the JDBC getter type used to read generated key column 1 for direct INSERT generated-key returns. |

### SQL named parameters

The same conventions as `@Query` apply: `:name:` for a single value, `:name++:` for collection/array expansion to a parenthesized list, and camelCase-to-snake_case matching for parameter names. Use `@InputParam(statementField = ...)` to override the SQL name.

### `returnedDataNameOrIndex`

For INSERT methods that return a generated key, the processor prepares the statement with generated-key options:

- `returnedDataNameOrIndex = "id"` produces `prepareStatement(sql, new String[]{"id"})`.
- `returnedDataNameOrIndex = "1"` produces `prepareStatement(sql, new int[]{1})`.
- The array can contain several entries; all entries must be numeric for `int[]`, otherwise all are treated as column names. Mixed numeric/string arrays become `String[]`.
- The public API Javadoc notes that PostgreSQL works only with column-name configuration; use column names with PostgreSQL.
- In the current implementation only `INSERT` forwards this attribute to statement preparation. `UPDATE` and `DELETE` generators do not request generated keys.

### `typeCustomize`

Used with `@Command` on INSERT methods that return a generated key directly (without `@FullColumnMap` or `@ResultSetMap`). The selected `JDBCITypeConverterEnum` type string overrides the `ResultSet` getter used for generated-key column 1. Available values are documented in [Type conversion](../features/type-conversion.md).

## Return type rules

The processor validates return types according to the operation:

| Configuration | Allowed return types | Generated behavior |
| --- | --- | --- |
| `returnRowsAffected = true` (INSERT/UPDATE/DELETE) | `int`, `Integer`, `long`, `Long` | Returns the value of `stmt.executeUpdate()`. |
| `INSERT`, `returnRowsAffected = false`, `void` | `void` | Executes the update and returns. |
| `INSERT`, `returnRowsAffected = false`, non-void | Any type the processor/generator can read via JDBC (sample uses `long`, `Integer`, `UUID`) | Executes update, calls `getGeneratedKeys()`, maps column 1 (or delegates to `@FullColumnMap` / `@ResultSetMap`), and returns the value. |
| `UPDATE`, `returnRowsAffected = false` | `void` is allowed; validator also accepts the received class type | `void` executes and returns. Non-void generated code uses the generated-key path; see limitations. |
| `DELETE`, `returnRowsAffected = false` | `void` only (unless `@FullColumnMap` bypasses this check) | Executes the delete and returns. |

Generated-key handling in detail:

- After `stmt.executeUpdate()`, generated code opens `try (var generatedKeys = stmt.getGeneratedKeys())`.
- If `generatedKeys.next()` is true, it maps column `1` using the JDBC getter for the return type (or `typeCustomize`, `@FullColumnMap`, or `@ResultSetMap`).
- If no generated-key row exists, it throws `IllegalStateException("Generated keys not found")`.

### `packException`

`None.class` (default) makes the generated method declare `throws SQLException` and rethrow `SQLException`. A custom `RuntimeException` subclass must declare a constructor taking `Throwable`; the generated method catches `SQLException` and throws `new CustomException(e)`, and does not declare `throws SQLException`.

```java
public class CustomSQLException extends RuntimeException {
    public CustomSQLException(Throwable cause) {
        super(cause);
    }
}
```

## Examples

Insert with rows affected:

```java
@Command(value = "INSERT INTO categories (name) VALUES (:name:)", returnRowsAffected = true)
int insertCategory(String name) throws SQLException;
```

Insert returning generated key:

```java
@Command(value = """
        INSERT INTO categories (name, created_at, updated_at)
        VALUES (:name:, :createdAt:, :updatedAt:)
        """, returnedDataNameOrIndex = "id")
long insertAndReturnId(String name, OffsetDateTime createdAt, OffsetDateTime updatedAt)
        throws SQLException;
```

Insert returning generated key as primitive/boxed and by index:

```java
@Command(value = "INSERT INTO categories (name) VALUES (:name:)", returnedDataNameOrIndex = "1")
Integer insertAndReturnIdByIndex(String name) throws SQLException;
```

Update with rows affected and `UPDATE` type:

```java
@Command(value = """
        UPDATE categories
           SET name = :name:,
               priority = :priority:
         WHERE id = :id:
        """, commandType = UPDATE, returnRowsAffected = true)
int updateCategory(String name, long priority, long id) throws SQLException;
```

Delete:

```java
@Command(value = "DELETE FROM categories WHERE id = :id:", commandType = DELETE)
void deleteById(Long id) throws SQLException;

@Command(value = "DELETE FROM categories WHERE id IN :ids++:",
         commandType = DELETE, returnRowsAffected = true)
int deleteByIds(List<Long> ids) throws SQLException;
```

DTO input with `@InputParam`:

```java
@Command(value = """
        INSERT INTO categories (name, created_at, updated_at)
        VALUES (:name:, :createdAt:, :updatedAt:)
        """, returnedDataNameOrIndex = "id")
long insertFromDto(CategoryDTO dto) throws SQLException;
```

Packed exception:

```java
@Command(value = "INSERT INTO categories_missing_table (name) VALUES (:name:)",
         packException = CustomSQLException.class)
void insertWithPackedException(String name);
```

Statement factory:

```java
@Command(statementFactory = "buildInsertWithFactory", returnedDataNameOrIndex = "id")
long insertWithFactory(String name, long priority) throws SQLException;

default PreparedStatement buildInsertWithFactory(String name, long priority,
                                                 Connection connection) throws SQLException {
    var built = DynamicQuery.create("""
            INSERT INTO categories (name, priority)
            VALUES (:name:, :priority:)
            """, stmt -> {
        stmt.setString(1, name);
        stmt.setLong(2, priority);
    }).build();
    return built.bind(connection.prepareStatement(built.sql(), new String[]{"id"}));
}
```

Generated-key custom mapper with `@FullColumnMap`:

```java
@Command(value = """
        INSERT INTO categories (name, created_at, updated_at)
        VALUES (:name:, :createdAt:, :updatedAt:)
        """, returnedDataNameOrIndex = "id")
@FullColumnMap("mapGeneratedId")
long insertAndMapId(String name, OffsetDateTime createdAt, OffsetDateTime updatedAt)
        throws SQLException;

default long mapGeneratedId(ResultSet rs) throws SQLException {
    return rs.getLong(1);
}
```

## Rules and limitations

- Exactly one class/DTO/record parameter **or** many simple parameters may be declared; with a class parameter it must be the only parameter. Every SQL parameter must have a matching method parameter/DTO property and every non-ignored method parameter/DTO property must be used by the SQL.
- `@ResultBuildStrategy`, `@ColumnMapRange`, and `@PropStrategy` configure read mapping and are not used for write results; write custom mapping uses `@FullColumnMap` and `@ResultSetMap`.
- `@InputMap` and `@InputMapRange` customize statement parameter binding but cannot be combined with `statementFactory`.
- `@FullColumnMap` cannot be combined with `@ColumnMapRange` or `@ResultSetMap`; with `@FullColumnMap`, `returnRowsAffected = true` and `void` return are rejected.
- A non-void `UPDATE` without `returnRowsAffected` is accepted when it returns the received DTO class type by validation, but `UpdateMethodGenerator` does not forward `returnedDataNameOrIndex` to `prepareStatement` and generation uses generated-key mapping. The sample only uses `void` or `returnRowsAffected = true` for updates; treat non-void non-rows-affected updates as unverified/limited.
- `DELETE` accepts only `void` unless `@FullColumnMap` is present; use `returnRowsAffected = true` for an affected-row count.
- When no explicit `returnedDataNameOrIndex` is configured, the statement is prepared without generated-key options; behavior of `getGeneratedKeys()` then depends on the JDBC driver.
- `typeCustomize` affects only direct INSERT generated-key reading; it does not alter parameter binding or `@FullColumnMap`/`@ResultSetMap` mappers.
- For factory methods, the factory must prepare the statement with the needed generated-key configuration itself.

## Related

- [`@DAO`](dao.md)
- [`@Query`](query.md)
- [`@InputParam`](input-param.md)
- [`@InputMap`](input-map.md)
- [`@InputMapRange`](input-map.md)
- [`@ResultSetMap`](result-set-map.md)
- [`@FullColumnMap`](full-column-map.md)
- [Statement factory](../features/statement-factory.md)
- [Dynamic query](../features/dynamic-query.md)
- [Type conversion](../features/type-conversion.md)

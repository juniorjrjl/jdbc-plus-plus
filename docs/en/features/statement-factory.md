# Statement factory

English | [Português - Brasil](../../pt-BR/features/statement-factory.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

The `statementFactory` attribute of [`@Query`](../annotations/query.md) and [`@Command`](../annotations/command.md) lets a DAO method build and bind its own `java.sql.PreparedStatement`. The processor still generates the method's connection ownership, null check, execution, result mapping, exception handling, and resource cleanup.

Use it when SQL structure or parameter binding is dynamic (for example with [`DynamicQuery`](dynamic-query.md)), or when `@InputParam`, `@InputMap`, or `@InputMapRange` cannot express the required binding.

## Configuration contract

Set `statementFactory = "methodName"` on `@Query` or `@Command` and leave `value` blank (its default).

The referenced factory method must satisfy all of the following, enforced by `CustomizationValidator`:

- **Location:** declared in the DAO type or one of its supertypes; inherited/overridden methods are resolved, and multiple distinct matching overloads cause an "ambiguous statement factory" processing error.
- **Name:** exactly the `statementFactory` value.
- **Parameters:** exactly the same parameter types as the annotated DAO method, in the same order, followed by one trailing `java.sql.Connection` parameter. The factory receives the annotated method's parameters unchanged.
- **Return type:** exactly `java.sql.PreparedStatement`.
- **Modifiers:** concrete instance method only. It must not be `static`, `private`, or `abstract`. It must be `public` or `protected`, or package-private when declared in the same package as the DAO type. Thus an interface can use a non-static `default` method, and an abstract class can use a concrete `public`/`protected` (or same-package package-private) method.
- **Throws:** only `java.sql.SQLException` (or subtypes), `RuntimeException` subtypes, or `Error`. Other checked exceptions are rejected during annotation processing.
- **Exclusive SQL:** a non-blank `value` cannot be combined with a non-blank `statementFactory`; processing fails if both are present.
- **Input customization conflict:** `statementFactory` cannot be combined with `@InputMap` or `@InputMapRange`; processing rejects either combination.
- **Parameter shape:** the annotated DAO method still follows the normal input parameter shape (many simple parameters or exactly one class/DTO/record parameter). Because no SQL is parsed from `value`, SQL-parameter-to-method-parameter validation is skipped, and `@InputParam` annotations are not applied by generated binding code.

## Generated execution behavior

The generated method:

1. Opens a `Connection` from the DAO's `DataSource`.
2. Calls `factoryName(methodParam1, methodParam2, ..., connection)` and assigns the returned statement.
3. Checks for `null` and throws `NullPointerException` with the exact message:

   ```text
   Statement factory <factoryMethodName> returned null
   ```

4. For reads, calls `statement.executeQuery()` and maps the result as usual.
5. For writes, calls `statement.executeUpdate()` and returns rows affected or generated keys as configured.
6. Closes the connection and statement (and result set when applicable) using try-with-resources.
7. Catches `SQLException` and either rethrows it or wraps it in the configured `packException` runtime exception.

The factory must not close the supplied connection or returned statement; the generated implementation owns both lifecycles. It must prepare the statement, bind all parameters, and return it ready to execute. For `@Command` generated-key returns, the factory must also prepare the statement with the generated-key options (for example `connection.prepareStatement(sql, new String[]{"id"})`); `returnedDataNameOrIndex` does not configure a factory-produced statement.

The factory method's own declared checked exception must be `SQLException`; if the generated method uses `packException`, generated code catches `SQLException` around the factory call as part of the method body and wraps it. Unchecked exceptions from the factory propagate normally.

## Examples

### Query with a simple factory

From the sample `SelectCategoryGenerationDAO`:

```java
@DAO
public interface SelectCategoryGenerationDAO {
    @Query(statementFactory = "buildFindRecordByName")
    CategorySelectRecordDTO findRecordByNameWithFactory(final String name)
            throws SQLException;

    default PreparedStatement buildFindRecordByName(final String name,
                                                    final Connection connection)
            throws SQLException {
        final var built = DynamicQuery.create("""
                SELECT id, name, priority, created_at, updated_at
                  FROM categories
                 WHERE name = :name:
                """, stmt -> stmt.setString(1, name)).build();
        return built.bind(connection.prepareStatement(built.sql()));
    }
}
```

Generated code checks that `buildFindRecordByName(...)` is non-null before executing.

### Dynamic SQL with conditional fragments

```java
@Query(statementFactory = "buildFindRecordByNameAndPriority")
CategorySelectRecordDTO findRecordByNameAndOptionalPriority(final String name,
                                                            final long priority,
                                                            final boolean filterPriority)
        throws SQLException;

default PreparedStatement buildFindRecordByNameAndPriority(final String name,
                                                           final long priority,
                                                           final boolean filterPriority,
                                                           final Connection connection)
        throws SQLException {
    final var built = DynamicQuery.create("""
            SELECT id, name, priority, created_at, updated_at
              FROM categories
             WHERE name = :name:
            """, stmt -> stmt.setString(1, name))
            .when(
                    filterPriority,
                    " AND priority = :priority:",
                    stmt -> stmt.setLong(2, priority)
            )
            .build();
    return built.bind(connection.prepareStatement(built.sql()));
}
```

### Multi-value parameter and binder

```java
@Query(statementFactory = "buildFindRecordsByIds")
List<CategorySelectRecordDTO> findRecordsByIdsWithFactory(final List<Long> ids)
        throws SQLException;

default PreparedStatement buildFindRecordsByIds(final List<Long> ids,
                                                final Connection connection)
        throws SQLException {
    final var built = DynamicQuery.create("""
            SELECT id, name, priority, created_at, updated_at
              FROM categories
            """)
            .append(
                    " WHERE id IN :ids++: ORDER BY id",
                    ids.size(),
                    stmt -> {
                        for (var index = 0; index < ids.size(); index++) {
                            stmt.setLong(index + 1, ids.get(index));
                        }
                    }
            )
            .build();
    return built.bind(connection.prepareStatement(built.sql()));
}
```

### Write command and generated keys

From `InsertCategoryDAO`:

```java
@Command(statementFactory = "buildInsertWithFactoryReturningId",
         returnedDataNameOrIndex = "id")
long insertWithFactoryReturningId(final String name, final long priority)
        throws SQLException;

default PreparedStatement buildInsertWithFactoryReturningId(final String name,
                                                            final long priority,
                                                            final Connection connection)
        throws SQLException {
    final var built = DynamicQuery.create("""
            INSERT INTO categories (name, priority)
            VALUES (:name:, :priority:)
            """, stmt -> {
        stmt.setString(1, name);
        stmt.setLong(2, priority);
    }).build();
    return built.bind(connection.prepareStatement(built.sql(), new String[]{"id"}));
}
```

The factory prepares with `new String[]{"id"}` itself because the generated implementation did not call `prepareStatement`.

### Packed exception with a factory

```java
@Command(statementFactory = "buildInsertWithFactoryPackedException",
         packException = CustomSQLException.class)
void insertWithFactoryPackedException(final String name);

default PreparedStatement buildInsertWithFactoryPackedException(
        final String name, final Connection connection) throws SQLException {
    final var built = DynamicQuery.create("""
            INSERT INTO categories_missing_table (name)
            VALUES (:name:)
            """, stmt -> stmt.setString(1, name)).build();
    return built.bind(connection.prepareStatement(built.sql()));
}
```

### Factory combined with full-column mapping

```java
@Query(statementFactory = "buildFindOptionalClassByName")
@FullColumnMap("mapCategory")
Optional<CategorySelectClassDTO> findOptionalClassByNameWithFactory(final String name)
        throws SQLException;
```

The factory controls SQL/binding, while `@FullColumnMap` controls result mapping.

## Rules and limitations

- The factory is only invoked by generated methods; it is not a general interceptor. It receives the raw method parameters in order plus `Connection`; no automatic DTO property expansion occurs.
- `@InputParam`, `@InputMap`, and `@InputMapRange` do not customize binding when a statement factory is present (`@InputMap` and `@InputMapRange` are explicitly rejected).
- `@ResultBuildStrategy`, `@PropStrategy` read mapping, `@ColumnMapRange`, `@FullColumnMap`, and `@ResultSetMap` affect result/key mapping as usual; they do not change the factory call.
- If the factory returns a statement whose SQL already has bound parameters, generated code calls only `executeQuery()`/`executeUpdate()` on it; it does not re-prepare or re-bind.
- Nullability check message is exact as shown; `NullPointerException` is not wrapped by `packException` (the generated catch handles `SQLException`).

## Related

- [`@Query`](../annotations/query.md)
- [`@Command`](../annotations/command.md)
- [`@InputMap`](../annotations/input-map.md)
- [`@FullColumnMap`](../annotations/full-column-map.md)
- [Dynamic query](dynamic-query.md)
- [Named parameter resolver](named-parameter-resolver.md)

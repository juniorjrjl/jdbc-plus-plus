# `@InputMap` and `@InputMapRange`

English | [Português - Brasil](../../pt-BR/annotations/input-map.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.method.customize.InputMap` and `InputMapRange` delegate `PreparedStatement` parameter binding for `@Query` and `@Command` methods to custom DAO methods. They replace all or part of the generated binding while the processor still prepares the statement, executes it, and closes all JDBC resources.

- `@InputMap`: `@Retention(SOURCE)`, `@Target(METHOD)`
- `@InputMapRange`: `@Retention(SOURCE)`, `@Target(METHOD)`, `@Repeatable(InputMapRanges.class)`
- `@InputMapRanges`: container annotation for repeated `@InputMapRange`; use repeated `@InputMapRange` annotations rather than declaring the container directly.

## Attributes

### `@InputMap`

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `String` | required | Name of the DAO method that binds all statement parameters. |

Generated call shape:

```java
inputMapMethod(stmt, methodParam1, methodParam2, /* ... */);
```

The return value is ignored. All parameters of the annotated DAO method are passed as-is in declaration order (including a DTO/record/collection parameter as the single object, not its individual properties).

### `@InputMapRange`

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `String` | required | Name of the DAO method called at the start of the range. |
| `start` | `int` | required | Inclusive first parsed statement parameter position, 1-based. |
| `end` | `int` | required | Inclusive last parsed statement parameter position, must be `>= start`. |

Generated call shape at a range starting at position `P`:

```java
rangeMethod(stmt, methodParam1, methodParam2, /* ... */, P);
```

The final `int` argument is the 1-based position (`P`) of the range start in the parsed statement parameter list. The return value is ignored. Parameters outside configured ranges continue to be bound by the normal generated binding.

### `@InputMapRanges`

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `InputMapRange[]` | required | Repeatable-annotation container; use it only implicitly by repeating `@InputMapRange`. |

## Validation and execution behavior

- Ranges are sorted by `start` before planning.
- For each range, processing requires `start >= 1`, `end >= start`, no overlap with a previous range (`start > previousEnd`), and `end <=` the number of parsed statement parameters. Violations throw `IllegalArgumentException` during annotation processing.
- For a range, generated binding skips normal binding of the covered parameter positions and invokes the mapper once at the range start; parameter binding position advances by `end - start + 1`.
- Range positions refer to the processor's parsed named-parameter list (one position per `:name:` or `:name++:` marker). For statements where each marker expands to one JDBC placeholder, this is also the 1-based JDBC placeholder position.
- `@InputMap` conflicts with a non-blank `statementFactory`: processing fails with an error if both are used. `@InputMapRange` also conflicts with `statementFactory`.
- If both `@InputMap` and `@InputMapRange` are present, the generator checks `@InputMap` first, emits the full custom binding call, and ignores the ranges. Avoid combining them.
- Unlike `@FullColumnMap` and `statementFactory`, `@InputMap` and `@InputMapRange` mapper signatures are **not validated by the processor validator**. The generated source calls the method directly, so a missing method or wrong signature fails during compilation of generated code.
- Declare the custom method as a concrete instance method reachable by the generated implementation (a `default` method in an interface or a `public`/`protected`/same-package concrete method in an abstract class). It should declare `throws SQLException` as needed; it receives the generated `PreparedStatement` and must bind rather than close it.
- `@InputMap`/`@InputMapRange` only customize input binding. Read result mapping (`@ResultBuildStrategy`, `@PropStrategy`, `@FullColumnMap`, `@ColumnMapRange`) and write keys/returns remain in effect.
- With `statementFactory`, binding is owned by the factory; `@InputMap` and `@InputMapRange` are rejected.
- When parameters include multi-value `:name++:` markers, normal input mapping handles expansion and iteration. A custom range treats each marker as one range position; if a range covers a marker, the custom method is responsible for binding all of its values. The final `int` position argument is still the parsed marker position, not necessarily the expanded JDBC index when earlier multi-value markers exist.

## Examples

### Full binding with `@InputMap`

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
@InputMap("bindInsert")
void insertWithBoundInput(String name, long priority) throws SQLException;

default void bindInsert(PreparedStatement stmt, String name, long priority)
        throws SQLException {
    stmt.setString(1, name);
    stmt.setLong(2, priority);
}
```

### Range binding for a DTO parameter

From the sample `SelectUserDAO` / `InsertUserDAO`, a UUID is stored as bytes. The range covers parsed parameter position `1` and receives the entire DTO as the method parameter argument:

```java
@DAO
public interface InsertUserDAO {
    @Command(value = """
            INSERT INTO users (user_identifier, first_name, last_name, email, birth_date)
            VALUES (:user_identifier:, :firstName:, :lastName:, :email:, :birthDate:)
            """, returnedDataNameOrIndex = "id")
    @ResultSetMap("toUUID")
    @InputMapRange(value = "toBytes", start = 1, end = 1)
    UUID insertReturnUUIDPKMySQLAndOracle(final UserInsertPKUUIDDTO dto)
            throws SQLException;

    default byte[] toBytes(final PreparedStatement stmt,
                           final UserInsertPKUUIDDTO dto,
                           final int paramIndex) throws SQLException {
        final var bb = ByteBuffer.wrap(new byte[16]);
        bb.putLong(dto.userIdentifier().getMostSignificantBits());
        bb.putLong(dto.userIdentifier().getLeastSignificantBits());
        stmt.setBytes(paramIndex, bb.array());
        return bb.array();
    }
}
```

Generated code calls `toBytes(stmt, dto, 1)`, ignores the returned `byte[]`, then binds the remaining statement parameters normally.

### Range binding on a read query

```java
@DAO
public interface SelectUserDAO {
    @Query(value = """
            SELECT id, user_identifier, first_name, last_name, email,
                   birth_date, created_at, updated_at
              FROM users
             WHERE id = :id:
            """)
    @ResultBuildStrategy(CONSTRUCTOR)
    @InputMapRange(value = "toBytes", start = 1, end = 1)
    @ColumnMapRange(value = "toUUID", start = 1, end = 1)
    @ColumnMapRange(value = "toUUID", start = 2, end = 2)
    Optional<UserClassConstructor> selectOptionalByMappedId(final UUID id)
            throws SQLException;

    default byte[] toBytes(final PreparedStatement stmt,
                           final UUID id,
                           final int paramIndex) throws SQLException {
        final var bb = ByteBuffer.wrap(new byte[16]);
        bb.putLong(id.getMostSignificantBits());
        bb.putLong(id.getLeastSignificantBits());
        stmt.setBytes(paramIndex, bb.array());
        return bb.array();
    }
}
```

### Multiple ranges

Repeat `@InputMapRange` for separate segments of the statement parameter list. Ranges are sorted by `start`; they must not overlap and must stay within the parsed statement parameter count.

## Rules and limitations

- Custom methods receive all method parameters on every call, followed by the range's start position for `@InputMapRange`. They are not given the current index for each individual parameter inside a range.
- The return value of both mapper forms is ignored.
- The generated mapper call does not validate or wrap custom binding exceptions beyond the surrounding method's `SQLException` handling; binding failures throw `SQLException` and follow the method's `packException` configuration.
- Do not close the supplied `PreparedStatement`; generated code owns its lifecycle.
- `@InputMap`/`@InputMapRange` do not alter SQL text or named-parameter resolution; they only replace parameter binding calls.
- For custom SQL and binding together, use [`statementFactory`](../features/statement-factory.md).

## Related

- [`@Query`](query.md)
- [`@Command`](command.md)
- [`@InputParam`](input-param.md)
- [Statement factory](../features/statement-factory.md)
- [Dynamic query](../features/dynamic-query.md)

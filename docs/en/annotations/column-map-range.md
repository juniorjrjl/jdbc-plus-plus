# `@ColumnMapRange`

English | [Português - Brasil](../../pt-BR/annotations/column-map-range.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.method.customize.ColumnMapRange` replaces a contiguous range of read result-mapping strategy positions with a custom DAO mapper method. It applies to `@Query` methods using constructor, static factory, setter, or builder mapping.

- `@Retention(SOURCE)`
- `@Target(METHOD)`
- `@Repeatable(ColumnMapRanges.class)`
- `@ColumnMapRanges` is the repeatable-annotation container: use repeated `@ColumnMapRange` annotations rather than declaring the container directly.

## Attributes

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `String` | required | Name of the custom DAO mapper method. |
| `start` | `int` | required | Inclusive first strategy position, 1-based. Must be `>= 1`. |
| `end` | `int` | required | Inclusive last strategy position, must be `>= start`. |

`@ColumnMapRanges` has one attribute:

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `ColumnMapRange[]` | required | Repeatable-annotation container; normally omitted in source code. |

## How positions are counted

Ranges refer to **mapping strategy positions**, not raw result-set column numbers directly:

- For `CONSTRUCTOR` mapping, strategies are constructor parameters in declaration order; positions `1..n` correspond to constructor arguments.
- For `STATIC_FACTORY` mapping, strategies are factory method parameters in declaration order; positions `1..n` correspond to factory arguments.
- For `SETTER` mapping, strategies are non-ignored fields in the order processed; positions correspond to those mapping strategies.
- For `BUILDER` mapping, strategies are non-ignored declared non-static fields of the builder in declaration order; positions correspond to those mapped builder properties.
- Ranges are sorted by `start` before planning. Each range requires `start >= 1`, `end >= start`, no overlap with a previous range (`start > previousEnd`), and `end <= strategy count`. Violations throw `IllegalArgumentException` during annotation processing.
- For each position covered by a range (`start` through `end`, inclusive), the generated code calls the mapper once with `(ResultSet, position)`, where `position` is the 1-based mapping position (`strategyIndex + 1`).
- For `CONSTRUCTOR` mapping, each mapper call result is passed as the constructor argument for its corresponding strategy position. Every constructor parameter still receives one argument.
- For `STATIC_FACTORY` mapping, each mapper call result is passed as the factory method argument for its corresponding strategy position.
- For `SETTER` and `BUILDER` mapping, each mapper call result is stored in a local `rs...` variable and passed to the corresponding setter (or builder setter) in the generated chain.
- The mapper receives the mapping position index, not an explicit column name or a strategy's custom `resultSetIndex`. For the common case where strategies follow the selected column order, position and JDBC column index match. A mapper typically reads the current row with `rs.get*(columnIndex)`.
- Result mapping does not use or modify the statement-binding `paramIndex` variable, so `@ColumnMapRange` works with both parameterized and unparameterized queries.
- `@ColumnMapRange` is ignored for simple-result generation and for `@FullColumnMap` (the annotation cannot be combined with `@FullColumnMap`; processing rejects the combination).
- Mapper signatures are **not validated by the processor**; generated source compilation enforces parameter/return compatibility with the generated call. Use a concrete instance method in the DAO or a supertype (for example a `default` method on an interface).
- The mapper must read from the supplied current result-set row and must not call `next()` or close the result set; generated code owns iteration and lifecycle.

## Example

From the sample `SelectUserDAO`, UUIDs are stored as bytes. The query maps two constructor strategy positions with two single-column ranges:

```java
@DAO
public interface SelectUserDAO {
    @Query(value = """
            SELECT id,
                   user_identifier,
                   first_name,
                   last_name,
                   email,
                   birth_date,
                   created_at,
                   updated_at
              FROM users
             WHERE id = :id:
            """)
    @ResultBuildStrategy(CONSTRUCTOR)
    @InputMapRange(value = "toBytes", start = 1, end = 1)
    @ColumnMapRange(value = "toUUID", start = 1, end = 1)
    @ColumnMapRange(value = "toUUID", start = 2, end = 2)
    Optional<UserClassConstructor> selectOptionalByMappedId(final UUID id)
            throws SQLException;

    default UUID toUUID(final ResultSet rs, final int columnIndex)
            throws SQLException {
        final var bb = ByteBuffer.wrap(rs.getBytes(columnIndex));
        final long mostSigBits = bb.getLong();
        final long leastSigBits = bb.getLong();
        return new UUID(mostSigBits, leastSigBits);
    }
}
```

Generated read code calls `toUUID(rs, 1)` and `toUUID(rs, 2)` while mapping the corresponding constructor positions.

The sample `SelectCategoryGenerationDAO` also exercises setter mapping, multi-position ranges, and an unparameterized query:

```java
@Query(value = """
        SELECT id,
               name,
               priority,
               created_at,
               updated_at
          FROM categories
         ORDER BY id
        """)
@ResultBuildStrategy(value = SETTER)
@ColumnMapRange(value = "toLowerCaseName", start = 2, end = 2)
@ColumnMapRange(value = "toOffsetDateTime", start = 4, end = 5)
List<CategorySelectClassDTO> findAllClassesWithColumnMapRange() throws SQLException;

default String toLowerCaseName(final ResultSet rs, final int columnIndex) throws SQLException {
    return rs.getString(columnIndex).toLowerCase(Locale.ROOT);
}

default OffsetDateTime toOffsetDateTime(final ResultSet rs, final int columnIndex)
        throws SQLException {
    return rs.getObject(columnIndex, OffsetDateTime.class);
}
```

For that method, generated code reads `id` and `priority` normally, calls `toLowerCaseName(rs, 2)` and assigns it with `setName`, and calls `toOffsetDateTime(rs, 4)` and `toOffsetDateTime(rs, 5)` and assigns them with `setCreatedAt` and `setUpdatedAt`. The sample also maps a record with constructor mapping using the same ranges.

## Details and limitations

- `@ColumnMapRange` affects read result mapping only; it does not alter SQL or input binding. For UUID input binding in the sample, `@InputMapRange` is used.
- The mapper signature is `(ResultSet, int)` and its return value must be compatible with the constructor parameter, factory parameter, or setter type at each covered position.
- Each covered position invokes the mapper once with that position's 1-based index.
- Multiple ranges must be non-overlapping and sorted internally by `start`; the generated order follows the sorted positions.
- The custom mapper bypasses the normal result-set getter for covered positions; `@PropStrategy` constructor/factory type mapping does not apply inside the range.

## Related

- [`@Query`](query.md)
- [`@ResultBuildStrategy`](result-build-strategy.md)
- [`@PropStrategy`](prop-strategy.md)
- [`@FullColumnMap`](full-column-map.md)
- [`@InputMap`](input-map.md)
- [Type conversion](../features/type-conversion.md)

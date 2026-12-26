# `@ResultSetMap`

English | [Português - Brasil](../../pt-BR/annotations/result-set-map.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.method.customize.ResultSetMap` delegates generated-key `ResultSet` mapping for a `@Command` method to a custom DAO method. It is used for write methods that return a generated primary key value.

- `@Retention(SOURCE)`
- `@Target(METHOD)`

## Attributes

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `String` | required | Name of the DAO method invoked with the generated-key `ResultSet` and the 1-based column position (currently `1`). |

## Actual generated behavior

For a write method that reaches generated-key mapping (non-void return, `returnRowsAffected = false`), the generated implementation does:

```java
stmt.executeUpdate();
try (var generatedKeys = stmt.getGeneratedKeys()) {
    if (generatedKeys.next()) {
        return mapperName(generatedKeys, 1);
    } else {
        throw new IllegalStateException("Generated keys not found");
    }
}
```

Therefore, in the current implementation:

- The mapper is invoked as `mapperName(ResultSet, int)` with the `ResultSet` positioned on the first generated-key row and the column position fixed to `1`.
- The mapper's return value must be assignable to the DAO method's declared return type; generated source compilation enforces this.
- The generated method owns and closes the `generatedKeys` `ResultSet` through try-with-resources. The mapper must read from the current row and must not close or advance the result set.
- If `generatedKeys.next()` is false, `IllegalStateException("Generated keys not found")` is thrown before the mapper is called.

## Where it applies

- `@ResultSetMap` is used by write generated-key generation only (`WriteMethodGenerator.buildReturnPK`).
- For `@Query` read methods, `@ResultSetMap` has no effect on result mapping; use [`@FullColumnMap`](full-column-map.md) or [`@ColumnMapRange`](column-map-range.md) for read customization.
- For `@Command`, it applies to the generated-key return path of non-void methods that are not `returnRowsAffected = true`. `returnedDataNameOrIndex` on `INSERT` is what configures `prepareStatement` to request generated keys; without it, `getGeneratedKeys()` behavior depends on the driver.
- It cannot be combined with [`@FullColumnMap`](full-column-map.md): processing fails when both are present.
- It conflicts with `@FullColumnMap` and is not used for `@Query` mapping. `@ResultSetMap` has no checked conflict with other annotations beyond that.
- The mapper method signature is **not validated by the processor**; a missing method or wrong signature fails when generated code is compiled.
- The method should be a concrete instance method available in the DAO type or a supertype (for example a `default` method on an interface).

## Example

From the sample `InsertUserDAO`:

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

    default UUID toUUID(final ResultSet rs, final int columnIndex)
            throws SQLException {
        final var bb = ByteBuffer.wrap(rs.getBytes(columnIndex));
        final long mostSigBits = bb.getLong();
        final long leastSigBits = bb.getLong();
        return new UUID(mostSigBits, leastSigBits);
    }
}
```

Generated code calls `toUUID(generatedKeys, 1)` after `generatedKeys.next()` succeeds.

## Details and limitations

- The `int` argument is always `1` in the current generator; the mapper does not receive `returnedDataNameOrIndex` or a dynamic index.
- With `@FullColumnMap`, the full-column mapper takes precedence and the two annotations cannot be combined.
- `@Command.returnedDataNameOrIndex` must be configured on INSERT (or the factory must prepare keys) for generated keys to be requested. For `UPDATE`/`DELETE`, generated-key preparation is not performed by their generators even though the non-void path can call `getGeneratedKeys()`; treat custom key returns on those command types as driver-dependent/unverified.
- `typeCustomize` is bypassed when `@ResultSetMap` is present; the custom mapper controls reading the generated key.

## Related

- [`@Command`](command.md)
- [`@FullColumnMap`](full-column-map.md)
- [`@ColumnMapRange`](column-map-range.md)
- [Type conversion](../features/type-conversion.md)

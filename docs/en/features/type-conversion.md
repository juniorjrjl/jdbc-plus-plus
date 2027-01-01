# Type conversion

English | [Português - Brasil](../../pt-BR/features/type-conversion.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

JDBC++ uses Java types and `br.com.jdbcpp.api.JDBCITypeConverterEnum` to select standard JDBC `PreparedStatement` setters and `ResultSet` getters in generated code. This page documents the public enum values, the exact built-in processor mappings, and how the `typeCustomize` overrides apply.

## `JDBCITypeConverterEnum`

`br.com.jdbcpp.api.JDBCITypeConverterEnum` is a public enum. Each constant has a nullable type string available through `String getType()`; `NONE.getType()` returns `null`.

| Enum constant | `getType()` value |
| --- | --- |
| `NONE` | `null` |
| `INT` | `"int"` |
| `LONG` | `"long"` |
| `DOUBLE` | `"double"` |
| `FLOAT` | `"float"` |
| `BOOLEAN` | `"boolean"` |
| `SHORT` | `"short"` |
| `BYTE` | `"byte"` |
| `STRING` | `"java.lang.String"` |
| `BIG_DECIMAL` | `"java.math.BigDecimal"` |
| `DATE` | `"java.sql.Date"` |
| `TIME` | `"java.sql.Time"` |
| `TIMESTAMP` | `"java.sql.Timestamp"` |
| `BYTES` | `"byte[]"` |

## Built-in input binding (`PreparedStatement` setters)

Generated input binding chooses a setter from the exact Java type string of the bound expression. Binding covers simple method parameters, DTO properties, and enum extraction results.

| Exact type | Generated setter |
| --- | --- |
| `int` | `setInt(index, value)` |
| `long` | `setLong(index, value)` |
| `double` | `setDouble(index, value)` |
| `float` | `setFloat(index, value)` |
| `boolean` | `setBoolean(index, value)` |
| `short` | `setShort(index, value)` |
| `byte` | `setByte(index, value)` |
| `java.lang.String` | `setString(index, value)` |
| `java.math.BigDecimal` | `setBigDecimal(index, value)` |
| `java.sql.Date` | `setDate(index, value)` |
| `java.sql.Time` | `setTime(index, value)` |
| `java.sql.Timestamp` | `setTimestamp(index, value)` |
| `byte[]` | `setBytes(index, value)` |
| Anything else | `setObject(index, value)` |

Notably, boxed wrappers such as `Integer`, `Long`, `Double`, `Boolean`, `byte[]` arrays are distinct from primitives where listed, and all fall into `setObject` except `String`, `BigDecimal`, `sql.Date`, `sql.Time`, `sql.Timestamp`, and `byte[]`. Types such as `UUID`, `OffsetDateTime`, `LocalDate`, and boxed primitives use `setObject`; driver support determines persistence.

### Enums on input

When a method parameter or DTO property is an enum, [`@InputParam.enumMethodValue`](../annotations/input-param.md) (default `"toString"`) selects a zero-argument enum method. The method's return type, not the enum type, determines the setter from the table above. For example:

- `toString` returns `String` → `setString`.
- `ordinal` returns `int` → `setInt`.
- a custom method returning `String` → `setString`.

### Input `typeCustomize` override

Set [`@InputParam(typeCustomize = ...)`](../annotations/input-param.md) on a simple parameter or DTO property to select the setter from the `JDBCITypeConverterEnum` type string instead of the bound expression's Java type. For enums, an explicit `typeCustomize` takes precedence over the inferred `enumMethodValue` return type for setter selection, while the bound expression remains the enum method call. `NONE` keeps the default selection.

## Built-in output mapping (`ResultSet` getters)

Generated readers choose a getter from the declared Java type of the result field, builder field, constructor parameter, static factory parameter, simple-result return/element type, or generated-key return type. The same mapping is used for `@PropStrategy` constructor/setter/builder/static-factory mapping, scalar/simple `@Query` results (from column `1`), and direct generated-key reading.

Set [`@PropStrategy(typeCustomize = ...)`](../annotations/prop-strategy.md) on a result field, builder field, constructor parameter, or static factory parameter to select the getter from the `JDBCITypeConverterEnum` type string instead of the declared type. This applies to setter, builder, constructor, and static factory mapping; `NONE` keeps the declared-type selection. If the selected type string is not one of the exact strings in the table, the getter falls back to `getObject(column, DeclaredType.class)`.

| Declared type | Generated getter |
| --- | --- |
| `int`, `java.lang.Integer` | `getInt(column)` |
| `long`, `java.lang.Long` | `getLong(column)` |
| `double`, `java.lang.Double` | `getDouble(column)` |
| `float`, `java.lang.Float` | `getFloat(column)` |
| `boolean`, `java.lang.Boolean` | `getBoolean(column)` |
| `short`, `java.lang.Short` | `getShort(column)` |
| `byte`, `java.lang.Byte` | `getByte(column)` |
| `java.lang.String` | `getString(column)` |
| `java.math.BigDecimal` | `getBigDecimal(column)` |
| `java.sql.Date` | `getDate(column)` |
| `java.sql.Time` | `getTime(column)` |
| `java.sql.Timestamp` | `getTimestamp(column)` |
| `byte[]` | `getBytes(column)` |
| Anything else | `getObject(column, Type.class)` |

### Null handling caveat for boxed types

Boxed numeric/boolean wrappers use the primitive `getInt`/`getLong`/etc. getters. With standard JDBC, SQL `NULL` returned from a primitive getter becomes the primitive default (`0`, `false`) and is then boxed, so an `Integer`/`Long` field may receive `0` rather than `null`. Use `@FullColumnMap` or a custom mapper if `NULL` distinction matters.

## Where `typeCustomize` applies

| Location | Status |
| --- | --- |
| `@Command.typeCustomize` | Passed to generated-key reading for direct generated-key returns of write methods. Selects the getter via the `JDBCITypeConverterEnum` type string instead of the method's return type. When `@FullColumnMap` or `@ResultSetMap` is present, the custom mapper handles the key and `typeCustomize` is bypassed. Only INSERT prepares generated-key columns. Not exercised by the sample tests. |
| `@PropStrategy.typeCustomize` | Selects the `ResultSet` getter from the enum type string instead of the declared result field, builder field, or parameter type for `SETTER`, `BUILDER`, `CONSTRUCTOR`, and `STATIC_FACTORY` result mapping. The selected getter's result must be assignable to the setter, builder setter parameter, constructor parameter, or factory parameter. Bypassed by `@FullColumnMap`; `@ColumnMapRange` custom segments use their mapper instead. |
| `@InputParam.typeCustomize` | Selects the `PreparedStatement` setter from the enum type string instead of the bound expression's Java type for simple parameters and DTO properties. For enums, an explicit `typeCustomize` takes precedence over the `enumMethodValue` return type. The selected setter must accept the bound expression's type. Not applied when a `statementFactory` supplies input binding. |

For output conversions not listed above, use the built-in fallback or a custom mapper such as [`@FullColumnMap`](../annotations/full-column-map.md) / [`@ColumnMapRange`](../annotations/column-map-range.md). For custom input binding use [`@InputMap`](../annotations/input-map.md) / [`@InputMapRange`](../annotations/input-map.md).

## Examples

Input binding by Java type:

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertCategory(String name, long priority) throws SQLException;
// setString(1, name); setLong(2, priority);

@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertCategoryBoxed(String name, Long priority) throws SQLException;
// setString(1, name); setObject(2, priority);
```

Enum conversion on input (from the sample):

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertInsertEnumToStringAndInt(
        @InputParam(statementField = "priority", enumMethodValue = "ordinal")
        CategoryTypeEnum categoryOrder,
        @InputParam(statementField = "name")
        CategoryTypeEnum categoryName
) throws SQLException;
// ordinal() returns int -> setInt; default toString() returns String -> setString
```

Input and output `typeCustomize` overrides (used by the sample):

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertSimpleWithCustomType(
        String name,
        @InputParam(typeCustomize = JDBCITypeConverterEnum.LONG) Long priority) throws SQLException;
// setString for name; setLong for priority instead of setObject.

public class CategoryCustomTypeClassDTO {
    @PropStrategy(typeCustomize = JDBCITypeConverterEnum.STRING)
    private String id; // getString("id") instead of getLong("id")
}
```

Output getters for built-in and fallback types:

```java
@PropStrategy
private long id;                 // getLong("id")
@PropStrategy
private OffsetDateTime createdAt; // getObject("created_at", OffsetDateTime.class)
@PropStrategy
private UUID userIdentifier;     // getObject("user_identifier", UUID.class)
```

`typeCustomize` on generated-key reading (not in the sample; verify against your driver):

```java
@Command(value = "INSERT INTO categories (name) VALUES (:name:)",
         returnedDataNameOrIndex = "id",
         typeCustomize = JDBCITypeConverterEnum.STRING)
String insertReturningStringId(String name) throws SQLException;
// Reads generated key column 1 with getString(1) and returns the String.
```

## Rules and limitations

- The mappings are based on exact type-string matches. A subtype, boxed wrapper, or `java.time` type not listed falls into `setObject`/`getObject(column, Type.class)`.
- `getObject(column, Type.class)` requires driver support for the requested type; the sample relies on it for `UUID`, `OffsetDateTime`, and `LocalDate`-style values.
- `@Command.typeCustomize`, `@PropStrategy.typeCustomize`, and `@InputParam.typeCustomize` do not validate assignability of the selected getter/setter to the declared or bound Java type; an incompatible combination fails when generated code compiles.
- `typeCustomize` changes only the selected JDBC getter or setter; it does not convert values between Java types or change SQL placeholder resolution.
- Enum binding uses the enum method return type, not the enum class; ensure the selected method exists and is accessible.
- Type conversion does not change SQL placeholder resolution; see [Named parameter resolver](named-parameter-resolver.md).

## Related

- [`@InputParam`](../annotations/input-param.md)
- [`@PropStrategy`](../annotations/prop-strategy.md)
- [`@Command`](../annotations/command.md)
- [`@Query`](../annotations/query.md)
- [`@FullColumnMap`](../annotations/full-column-map.md)
- [Named parameter resolver](named-parameter-resolver.md)

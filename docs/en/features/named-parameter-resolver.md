# Named parameter resolver

English | [Português - Brasil](../../pt-BR/features/named-parameter-resolver.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.dynamic.NamedParameterResolver` is a public final utility class that converts JDBC++ named parameters in a SQL string into standard JDBC `?` placeholders. It performs text substitution only; it does not create statements, bind values, or open connections.

It is used by [`DynamicQuery`](dynamic-query.md) at build time. The processor's own `@Query` and `@Command` SQL parsing follows the same marker conventions, but generated methods do not call this public class directly.

## Constructor

The class is `public final` with a private constructor; use its static methods.

## Marker syntax

| Marker | Resolution |
| --- | --- |
| `:name:` | One `?` placeholder. |
| `:name++:` | A parenthesized, comma-and-space separated list of `?` placeholders, one per configured value (for example `(?, ?, ?)`). |

- `name` consists of one or more characters from `[A-Za-z0-9_]`.
- A `:` that does not start a valid marker is copied unchanged.
- A sequence starting with `:` and a valid name is only treated as a marker when immediately followed by `:` (single value) or `++:` (multi-value). Otherwise the scanned text is copied unchanged.
- Text outside markers, whitespace, SQL punctuation, and other colons are preserved exactly.
- A multi-value count of `0` is non-negative and resolves to `()`.

## Static methods

| Method | Behavior |
| --- | --- |
| `static String resolve(String query)` | Resolves simple `:name:` markers. If the query contains any `:name++:` marker, throws `IllegalArgumentException` with message `No size provided for multi-value parameter: <name>`. |
| `static String resolve(String query, int multiValueSize)` | Resolves every `:name++:` marker in the query using the same count. Throws `IllegalArgumentException` with message `Multi-value size must be non-negative: <size>` immediately when `multiValueSize < 0`. |
| `static String resolve(String query, Map<String, IntSupplier> parameterCounts)` | Resolves simple markers and resolves each distinct multi-value parameter name through its `IntSupplier` entry in the map. |

### `resolve(String query, Map<String, IntSupplier> parameterCounts)` details

- A `null` `query` or `null` `parameterCounts` throws `NullPointerException` (parameters `query` and `parameterCounts`).
- For each distinct `:name++:` name, the map is consulted once per `resolve` call; the resulting count is cached and reused for repeated occurrences of that name in the same query.
- If the map has no entry for a multi-value name, throws `IllegalArgumentException` with message `No size provided for multi-value parameter: <name>`.
- If a supplier returns a negative count, throws `IllegalArgumentException` with message `Multi-value size must be non-negative for parameter <name>: <count>`.
- The supplier for a name is invoked only when that `:name++:` marker occurs in the query.
- A `null` `IntSupplier` entry is treated as missing and produces the same `No size provided...` error.

## Examples

Simple markers:

```java
String sql = NamedParameterResolver.resolve(
        "SELECT id, name FROM categories WHERE id = :id: AND name = :name:"
);
// SELECT id, name FROM categories WHERE id = ? AND name = ?
```

Multi-value marker with a fixed size:

```java
String sql = NamedParameterResolver.resolve(
        "SELECT id FROM categories WHERE id IN :ids++: ORDER BY id",
        3
);
// SELECT id FROM categories WHERE id IN (?, ?, ?) ORDER BY id
```

Per-name counts:

```java
Map<String, IntSupplier> counts = Map.of(
        "ids", () -> ids.size(),
        "priorities", () -> priorities.size()
);
String sql = NamedParameterResolver.resolve(
        "SELECT id FROM categories WHERE id IN :ids++: AND priority IN :priorities++:",
        counts
);
```

The map overload resolves both markers independently; each supplier is called once for its distinct name.

Invalid marker handling:

```java
// Throws IllegalArgumentException: No size provided for multi-value parameter: ids
NamedParameterResolver.resolve("SELECT id FROM categories WHERE id IN :ids++:");

// Throws IllegalArgumentException: Multi-value size must be non-negative: -1
NamedParameterResolver.resolve("SELECT id FROM categories WHERE id IN :ids++:", -1);

// Throws IllegalArgumentException: Multi-value size must be non-negative for parameter ids: -2
NamedParameterResolver.resolve("SELECT id IN :ids++:", Map.of("ids", () -> -2));

// No valid trailing delimiter: returns the text unchanged
NamedParameterResolver.resolve("SELECT ':notAParam' AS text");
```

## Rules and limitations

- Resolution is pure string rewriting and does not parse full SQL; markers inside string literals or comments are replaced the same way as markers in SQL code. Avoid marker-like text in literals/comments or construct it dynamically.
- The resolver never binds values. You must bind one parameter per generated `?` in placeholder order; use [`DynamicQuery`](dynamic-query.md) and a `StatementBinder` for consumer-owned binding.
- Parameter names are case-sensitive and are not converted from camelCase to snake_case by this utility. Use the exact name written in the SQL.
- Error messages are part of the observed exception text; matching on the parameter name suffix is the most stable approach if needed.
- The utility is stateless apart from per-call count caching and is safe to call independently; caching lasts only for the duration of one `resolve` invocation.

## Related

- [`DynamicQuery`](dynamic-query.md)
- [Statement factory](statement-factory.md)
- [`@Query`](../annotations/query.md)
- [`@Command`](../annotations/command.md)

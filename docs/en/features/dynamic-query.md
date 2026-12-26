# Dynamic query

English | [Português - Brasil](../../pt-BR/features/dynamic-query.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.dynamic.DynamicQuery` composes SQL fragments with optional consumer-owned parameter-binding callbacks and resolves JDBC++ named parameters when `build()` is called. It is part of the public API and is also commonly used inside [`statementFactory`](statement-factory.md) methods in the sample.

- `public final class DynamicQuery`
- It never creates connections or `PreparedStatement`s. The consumer owns JDBC resources and must prepare the statement from the built SQL before binding.

## Core types

### `DynamicQuery.StatementBinder`

```java
@FunctionalInterface
public interface StatementBinder {
    void bind(PreparedStatement statement) throws SQLException;
}
```

A consumer-owned callback that binds parameters on the supplied prepared statement. Binders are invoked in fragment registration order and must not close the statement.

### `DynamicQuery.BuiltQuery`

Immutable snapshot returned by `build()`:

| Method | Behavior |
| --- | --- |
| `String sql()` | Returns the resolved SQL with JDBC `?` placeholders. |
| `PreparedStatement bind(PreparedStatement statement) throws SQLException` | Rejects `null` with `NullPointerException` (`"statement"`), invokes every included fragment binder in order on the same statement, and returns the same statement. Does not close or replace the statement. |

The snapshot copies the resolved SQL and the list of included binders. Later changes to the `DynamicQuery` or re-evaluation of `BooleanSupplier` conditions do not change an existing `BuiltQuery`. Calling `bind` more than once re-invokes all binders on each supplied statement.

## Creating and building queries

### Factory methods

| Method | Behavior |
| --- | --- |
| `static DynamicQuery create(String mainSql)` | Starts with an unconditional main SQL fragment. `null` `mainSql` throws `NullPointerException` (`"mainSql"`). No binder is attached. |
| `static DynamicQuery create(String mainSql, StatementBinder binder)` | Same, with a required non-null main binder. `null` binder throws `NullPointerException` (`"binder"`). |

The `create` fragment has **no multi-value size** configured. Because `build()` resolves the main fragment with the no-size resolver, a `:name++:` marker in the main SQL throws `IllegalArgumentException("No size provided for multi-value parameter: name")` at build time. Put `:name++:` SQL in an appended/conditional fragment that supplies a size, or use the main SQL with single-value `:name:` markers.

### Fragment registration methods

All registration methods mutate and return the same `DynamicQuery` instance. Fragments are concatenated in registration order with no automatically inserted separators; include spaces/newlines in the SQL strings.

| Method group | Behavior |
| --- | --- |
| `append(String sql)` | Appends an unconditional SQL fragment with no binder and no multi-value size. `null` SQL throws `NullPointerException` (`"sql"`). |
| `append(String sql, @Nullable StatementBinder binder)` | Unconditional fragment with an optional binder; `null` binder means no binding callback. |
| `append(String sql, int multiValueSize)` | Unconditional fragment with a size used for every `:name++:` marker in that fragment. Negative size throws `IllegalArgumentException("Multi-value size must be non-negative: ...")` immediately. |
| `append(String sql, int multiValueSize, @Nullable StatementBinder binder)` | Same with an optional binder. |
| `when(boolean condition, String sql)` / `when(boolean condition, String sql, @Nullable StatementBinder binder)` / `when(boolean condition, String sql, int multiValueSize)` / `when(boolean condition, String sql, int multiValueSize, @Nullable StatementBinder binder)` | Registers a fragment included only when `condition` is `true` at `build()` time. |
| `when(BooleanSupplier condition, ...)` with the same `(sql)`, `(sql, binder)`, `(sql, multiValueSize)`, `(sql, multiValueSize, binder)` forms | Condition is evaluated at each `build()` call. `null` condition throws `NullPointerException` (`"condition"`); negative size throws `IllegalArgumentException` at registration. |
| `whenNot(boolean condition, ...)` and `whenNot(BooleanSupplier condition, ...)` with the same four `(sql)`, `(sql, binder)`, `(sql, multiValueSize)`, `(sql, multiValueSize, binder)` forms | Includes the fragment when `condition` is `false` at build time. `null` `BooleanSupplier` throws `NullPointerException` (`"condition"`). |

All overloads reject `null` SQL and negative multi-value sizes. Conditions and binders are stored until build/bind; conditions run during `build()`.

### `build()`

```java
BuiltQuery built = dynamicQuery.build();
```

- Iterates registered fragments in order and evaluates each fragment condition.
- For included fragments, resolves named parameters with `NamedParameterResolver`:
  - if a fragment has a `multiValueSize`, every `:name++:` in that fragment expands using that size;
  - otherwise it calls the no-size resolver, which rejects `:name++:`.
- Concatenates resolved SQL exactly and collects non-null binders in inclusion order.
- `:name:` becomes `?`.
- `:name++:` becomes a parenthesized comma-space list, for example `(?, ?, ?)`. A size of `0` is accepted (non-negative) and produces `()`.
- Returns a `BuiltQuery` snapshot.

## Examples

### Main SQL with a binder

From the sample `SelectCategoryGenerationDAO`:

```java
final var built = DynamicQuery.create("""
        SELECT id, name, priority, created_at, updated_at
          FROM categories
         WHERE name = :name:
        """, stmt -> stmt.setString(1, name)).build();
try (var stmt = connection.prepareStatement(built.sql())) {
    built.bind(stmt);
    // execute stmt
}
```

### Conditional fragment

```java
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
```

This is the sample's `buildFindRecordByNameAndPriority` factory. The conditional fragment carries its own leading space and its own binder; if the condition is false, the fragment and binder are both omitted.

### Multi-value fragment with per-element binding

From the sample `buildFindRecordsByIds` factory:

```java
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
```

The `multiValueSize` (`ids.size()`) resolves `:ids++:` to that many placeholders; the binder manually binds each element starting at JDBC index `1`.

### Reusing a built snapshot

```java
var built = DynamicQuery.create("SELECT id, name FROM categories WHERE id = :id:",
                stmt -> stmt.setLong(1, 10L))
        .build();

try (var first = connection.prepareStatement(built.sql());
     var second = connection.prepareStatement(built.sql())) {
    built.bind(first);
    built.bind(second); // invokes the same binder again on a new statement
}
```

## Details and limitations

- This class only composes SQL strings and binder callbacks. It does not open connections, prepare statements, execute queries, close statements, or manage transactions.
- Because JDBC fixes SQL at prepare time, always call `connection.prepareStatement(built.sql())` first and then `built.bind(statement)`. Do not prepare with a different SQL and assume binders line up.
- Binder parameter indexes are fully consumer-managed. If conditional fragments change SQL shape, keep binder indices and SQL in sync; `DynamicQuery` does no validation of JDBC placeholder counts against binders.
- `DynamicQuery` registration methods are fluent and mutable; `build()` snapshots included fragments and binders. Conditions may be evaluated more than once across multiple `build()` calls, so avoid side effects in `BooleanSupplier`s if re-building.
- `build()` propagates `RuntimeException`s from conditions and `IllegalArgumentException` from unresolved `:name++:` markers.
- `bind` propagates `SQLException` from the first failing binder; it does not wrap it.
- The class does not document thread safety; do not mutate a `DynamicQuery` concurrently without external synchronization.
- Named-parameter parsing follows the conventions described in [Named parameter resolver](named-parameter-resolver.md). Names are matched with `[A-Za-z0-9_]+` and markers must end with `:` or `++:`.

## Related

- [Named parameter resolver](named-parameter-resolver.md)
- [Statement factory](statement-factory.md)
- [`@Query`](../annotations/query.md)
- [`@Command`](../annotations/command.md)

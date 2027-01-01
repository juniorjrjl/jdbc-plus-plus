# JDBC++ Documentation

English | [Português - Brasil](README.pt-BR.md)

Documentation for the public API exposed by `jdbc-plus-plus-api` and the behavior implemented by `jdbc-plus-plus-processor`.

## Getting Started

- [Getting Started](../README.md)

## Annotations

- [`@DAO`](en/annotations/dao.md) — Declares interfaces or abstract classes whose DAO implementation is generated.
- [`@Query`](en/annotations/query.md) — Declares read methods and configures SQL, statement factory, and exception packing.
- [`@Command`](en/annotations/command.md) — Declares insert, update, and delete methods, including generated-key and rows-affected returns.
- [`@ResultBuildStrategy`](en/annotations/result-build-strategy.md) — Chooses constructor, setter, static factory, or simple-result mapping and the collection implementation.
- [`@InputParam`](en/annotations/input-param.md) — Customizes how method parameters and DTO properties map to SQL parameters.
- [`@PropStrategy`](en/annotations/prop-strategy.md) — Maps result class fields, builder fields, and constructor/factory parameters to result set columns and setters.
- [`@InputMap`](en/annotations/input-map.md) — Delegates all or part of statement parameter binding to custom DAO methods.
- [`@ResultSetMap`](en/annotations/result-set-map.md) — Delegates generated-key `ResultSet` mapping to a custom DAO method.
- [`@ColumnMapRange`](en/annotations/column-map-range.md) — Replaces a range of result-mapping strategy positions with a custom method.
- [`@FullColumnMap`](en/annotations/full-column-map.md) — Delegates complete mapping of a result row to a custom method.

## Features

- [Statement factory](en/features/statement-factory.md) — Builds and binds a `PreparedStatement` manually for `@Query` and `@Command`.
- [Dynamic query](en/features/dynamic-query.md) — Composes SQL fragments and consumer-owned parameter binders conditionally at build time.
- [Named parameter resolver](en/features/named-parameter-resolver.md) — Converts `:name:` and `:name++:` markers into JDBC placeholders.
- [Type conversion](en/features/type-conversion.md) — `JDBCITypeConverterEnum` values and built-in processor type mappings.
- [Spring integration](en/features/spring-integration.md) — Using JDBC++ with Spring and integrating generated DAOs with `@Transactional`.

## Language versions

Every page has a Portuguese counterpart under [`docs/pt-BR`](README.pt-BR.md). Relative links connect mirror pages and related pages in both languages.

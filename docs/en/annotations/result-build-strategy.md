# `@ResultBuildStrategy`

English | [Português - Brasil](../../pt-BR/annotations/result-build-strategy.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.method.read.ResultBuildStrategy` configures how `@Query` results are built: by constructor, by setters, or as a simple value, and which concrete collection implementation is used for collection return types.

- `@Retention(SOURCE)`
- `@Target(METHOD)` — applies only to `@Query` methods.

## Attributes

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `ResultBuildStrategyType` | required (no default) | Mapping strategy: `CONSTRUCTOR`, `SETTER`, or `SIMPLE_RESULT`. |
| `collectionImplementationResult` | `Class<? extends Collection>` | `Collection.class` | Concrete collection implementation for collection-returning query methods. |

### `value` — `ResultBuildStrategyType`

| Value | Meaning |
| --- | --- |
| `CONSTRUCTOR` | Instantiates the result class using a public constructor and passes result-set values as constructor arguments. |
| `SETTER` | Instantiates the result class with its no-arg constructor and calls setter methods for each mapped field. |
| `SIMPLE_RESULT` | Treats the result as a single simple value rather than a result class. |

#### Default selection

- **Records** always use `CONSTRUCTOR` mapping. The processor checks `isRecord` before reading the annotation value, so a different `value` on a record is ignored.
- **Classes** use the annotation's `value` when present; otherwise they default to `SETTER`. Explicit `SIMPLE_RESULT` on a non-record class routes directly to simple-result handling without building constructor or setter strategies.
- **Simple/scalar types** (primitives, wrappers, `String`, `BigDecimal`, `BigInteger`, `java.util.Date`, `UUID`, temporal types, and enums) are treated as simple results automatically. `@ResultBuildStrategy` is not required and does not change that path.
- Collections of simple elements are also handled as simple results.
- `@FullColumnMap` bypasses `@ResultBuildStrategy` completely.

### `collectionImplementationResult`

Used only when the `@Query` method returns a collection generic type such as `List<T>`, `Set<T>`, or `Collection<T>`.

- If omitted, the processor keeps the declared return type and instantiates `ArrayList` for `List`/`Collection` and `HashSet` for `Set` (or uses a concrete declared collection type as-is).
- When a concrete class such as `LinkedList.class` or `LinkedHashSet.class` is supplied, generated code creates and returns that implementation (the generated method's return type may become the concrete type, which is a valid covariant override of the declared interface).
- If `Collection.class` (the default) is resolved to the `Collection` interface, the generator falls back to the method's return type behavior.
- The attribute is meaningful even on records, because records still use `CONSTRUCTOR` for elements while the container can be customized.


## Examples

Default constructor mapping for a record:

```java
@Query(value = "SELECT id, name, priority, created_at, updated_at FROM categories WHERE id = :id:")
CategorySelectRecordDTO findRecordById(long id) throws SQLException;
```

Default setter mapping for a class:

```java
@Query(value = "SELECT id, name, priority, created_at, updated_at FROM categories WHERE name = :name:")
CategorySelectClassDTO findClassByName(String name) throws SQLException;
```

Setter strategy with custom collection implementation:

```java
@Query(value = "SELECT id, name, priority, created_at, updated_at FROM categories ORDER BY id")
@ResultBuildStrategy(value = SETTER, collectionImplementationResult = LinkedList.class)
List<CategorySelectClassDTO> findAllClassesAsLinkedList() throws SQLException;
```

Constructor strategy (records) with custom set implementation:

```java
@Query(value = "SELECT id, name, priority, created_at, updated_at FROM categories")
@ResultBuildStrategy(value = CONSTRUCTOR, collectionImplementationResult = LinkedHashSet.class)
Set<CategorySelectRecordDTO> findAllRecordsAsLinkedHashSet() throws SQLException;
```

## Strategy behavior details

### CONSTRUCTOR

- The result class must have **exactly one public constructor with at least one parameter**; otherwise processing fails with a message asking for a public constructor with parameters / only one constructor.
- Result values are mapped to constructor parameters in parameter order, starting at position `1`. SQL columns must be selected in the same order as the constructor parameters; names are not used to match constructor arguments.
- `@PropStrategy` on a constructor parameter is optional; when present, only `typeCustomize` is used (to select the `ResultSet` getter). The other attributes are not used for constructor mapping.
- Records use their canonical constructor automatically.

### SETTER

- The result class must have a no-arg constructor.
- Every field of the result class must be annotated with `@PropStrategy`; a missing annotation fails processing with `"@PropStrategy annotation must not be null"`.
- Non-ignored fields need a public setter: custom method from `PropStrategy.value()`, `set<FieldName>(fieldType)`, or fallback method named exactly as the field with matching parameter type.
- By default columns are read by name, converting the field name from camelCase to snake_case (`createdAt` → `"created_at"`). If index-based access is enabled, all mappings use 1-based sequential column indexes instead. See [`@PropStrategy`](prop-strategy.md) for the exact index-mode rules.

### SIMPLE_RESULT

- The processor selects simple-result handling automatically for simple/scalar return types and collections of simple elements.
- Simple results are read from result-set column `1` using the built-in getter for the return/element type (see [Type conversion](../features/type-conversion.md)). SQL must select the scalar value as the first column; additional columns are ignored.
- A single simple result is returned directly when a row exists. If no row exists, reference return types return `null` and primitive return types return their primitive default (`false`, `0`, `0L`, `0.0f`, `0.0d`, or `'\0'`).
- `Optional<T>` of a simple type returns `Optional.of(value)` when a row exists and `Optional.empty()` otherwise.
- A collection of simple elements loops over the rows, reads column `1` for each row, adds the value to the collection, and returns an empty collection when there are no rows.
- Explicit `@ResultBuildStrategy(SIMPLE_RESULT)` on a non-record class forces the simple-result path without building constructor or setter strategies, so `@PropStrategy`, setter, and no-arg-constructor requirements do not apply. For a class result type, reading uses `ResultSet.getObject(1, Type.class)`, which depends on driver support.
- Records ignore `value` and always use `CONSTRUCTOR`, so `SIMPLE_RESULT` on a record has no effect.
- `@FullColumnMap` bypasses simple-result handling.

## Details and limitations

- `@ResultBuildStrategy` is read only for `@Query`; putting it on `@Command` has no documented effect.
- The processor does not validate that `collectionImplementationResult` is assignable to the declared collection interface; an incompatible class fails when generated code compiles.
- Records ignore the `value` attribute because record detection takes precedence; only the collection implementation is used.
- Full-column mapping (`@FullColumnMap`) overrides the whole result mapping and bypasses this annotation.
- For column-by-name mapping, SQL aliases can make fields whose camelCase name does not directly convert to a SQL column name (the sample uses `SELECT id AS category_id, ...` for an indexed DTO, and standard camelCase→snake_case for field-based mapping).
- Missing public setters/no-arg constructors, multiple public constructors, or missing constructor parameters produce annotation-processing errors, not runtime errors.

## Related

- [`@Query`](query.md)
- [`@PropStrategy`](prop-strategy.md)
- [`@ColumnMapRange`](column-map-range.md)
- [`@FullColumnMap`](full-column-map.md)
- [`@InputParam`](input-param.md)
- [Type conversion](../features/type-conversion.md)

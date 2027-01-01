# `@ResultBuildStrategy`

English | [Português - Brasil](../../pt-BR/annotations/result-build-strategy.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.method.read.ResultBuildStrategy` configures how `@Query` results are built: by constructor, by setters, by builder API, by a static factory method, or as a simple value, and which concrete collection implementation is used for collection return types.

- `@Retention(SOURCE)`
- `@Target(METHOD)` — applies only to `@Query` methods.

## Attributes

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `ResultBuildStrategyType` | required (no default) | Mapping strategy: `CONSTRUCTOR`, `SETTER`, `STATIC_FACTORY`, `BUILDER`, or `SIMPLE_RESULT`. |
| `factoryMethod` | `String` | `""` | Name of the public static factory method used when `value` is `STATIC_FACTORY`. Required for that strategy; blank values are rejected. Ignored for other strategies. |
| `builderFactoryMethod` | `String` | `"builder"` | Name of the public static builder factory method on the result class used when `value` is `BUILDER`. Blank values are rejected. Ignored for other strategies. |
| `builderSetterPrefix` | `String` | `""` | Prefix for derived builder setter names when `value` is `BUILDER`. Ignored for other strategies. |
| `builderSetterSuffix` | `String` | `""` | Suffix for derived builder setter names when `value` is `BUILDER`. Ignored for other strategies. |
| `builderTerminalMethod` | `String` | `"build"` | Name of the public zero-argument builder terminal method returning the result when `value` is `BUILDER`. Blank values are rejected. Ignored for other strategies. |
| `collectionImplementationResult` | `Class<? extends Collection>` | `Collection.class` | Concrete collection implementation for collection-returning query methods. |

### `value` — `ResultBuildStrategyType`

| Value | Meaning |
| --- | --- |
| `CONSTRUCTOR` | Instantiates the result class using a public constructor and passes result-set values as constructor arguments. |
| `SETTER` | Instantiates the result class with its no-arg constructor and calls setter methods for each mapped field. |
| `STATIC_FACTORY` | Creates the result by calling the configured public static factory method declared on the result class, passing result-set values as factory arguments. |
| `BUILDER` | Obtains a builder from the result class, calls one fluent setter per mapped property, and calls the terminal method to create the result. |
| `SIMPLE_RESULT` | Treats the result as a single simple value rather than a result class. |

#### Default selection

- **Records** use `CONSTRUCTOR` mapping by default. Explicit `STATIC_FACTORY` and `BUILDER` are honored for records; other explicit `value` settings are ignored for records because record detection otherwise selects `CONSTRUCTOR`.
- **Classes** use the annotation's `value` when present; otherwise they default to `SETTER`. Explicit `SIMPLE_RESULT` on a non-record class routes directly to simple-result handling without building constructor, factory, setter, or builder strategies.
- **Static factory** requires explicit `value = STATIC_FACTORY` and a non-blank `factoryMethod`. It can be used with classes and records.
- **Builder** requires explicit `value = BUILDER`. It can be used with classes and records that expose a compatible builder API.
- **Simple/scalar types** (primitives, wrappers, `String`, `BigDecimal`, `BigInteger`, `java.util.Date`, `UUID`, temporal types, and enums) are treated as simple results automatically. `@ResultBuildStrategy` is not required and does not change that path.
- Collections of simple elements are also handled as simple results.
- `@FullColumnMap` bypasses `@ResultBuildStrategy` completely.

### `collectionImplementationResult`

Used only when the `@Query` method returns a collection generic type such as `List<T>`, `Set<T>`, or `Collection<T>`.

- If omitted, the processor keeps the declared return type and instantiates `ArrayList` for `List`/`Collection` and `HashSet` for `Set` (or uses a concrete declared collection type as-is).
- When a concrete class such as `LinkedList.class` or `LinkedHashSet.class` is supplied, generated code creates and returns that implementation (the generated method's return type may become the concrete type, which is a valid covariant override of the declared interface).
- If `Collection.class` (the default) is resolved to the `Collection` interface, the generator falls back to the method's return type behavior.
- The attribute is meaningful even on records, because the element mapping still uses constructor or explicit static-factory mapping while the container can be customized.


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

Static factory strategy:

```java
public record CategoryStaticFactoryDTO(long id, String name) {
    public static CategoryStaticFactoryDTO from(long id, String name) {
        return new CategoryStaticFactoryDTO(id, name);
    }
}

@Query(value = "SELECT id, name FROM categories WHERE id = :id:")
@ResultBuildStrategy(value = STATIC_FACTORY, factoryMethod = "from")
CategoryStaticFactoryDTO findClassByIdWithStaticFactory(long id) throws SQLException;
```

Builder strategy with default conventions (`builder`, property-name setters, `build`):

```java
public class CategoryBuilderDTO {
    private long id;
    private String name;

    private CategoryBuilderDTO(Builder builder) { ... }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private long id;
        private String name;

        public Builder id(long id) { this.id = id; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public CategoryBuilderDTO build() { ... }
    }
}

@Query(value = "SELECT id, name FROM categories WHERE id = :id:")
@ResultBuildStrategy(BUILDER)
CategoryBuilderDTO findBuilderById(long id) throws SQLException;
```

Builder strategy with custom conventions and a per-builder-field override:

```java
public class CategoryCustomBuilderDTO {
    private long id;
    private String name;

    public static CustomBuilder newBuilder() { ... }

    public static class CustomBuilder {
        private long id;
        @PropStrategy(value = "customName")
        private String name;

        public CustomBuilder withIdValue(long id) { ... }
        public CustomBuilder customName(String name) { ... }
        public CategoryCustomBuilderDTO create() { ... }
    }
}

@Query(value = "SELECT id, name FROM categories WHERE id = :id:")
@ResultBuildStrategy(
        value = BUILDER,
        builderFactoryMethod = "newBuilder",
        builderSetterPrefix = "with",
        builderSetterSuffix = "Value",
        builderTerminalMethod = "create"
)
CategoryCustomBuilderDTO findCustomBuilderById(long id) throws SQLException;
```

## Strategy behavior details

### CONSTRUCTOR

- The result class must have **exactly one public constructor with at least one parameter**; otherwise processing fails with a message asking for a public constructor with parameters / only one constructor.
- Result values are mapped to constructor parameters in parameter order, starting at position `1`. SQL columns must be selected in the same order as the constructor parameters; names are not used to match constructor arguments.
- `@PropStrategy` on a constructor parameter is optional; when present, only `typeCustomize` is used (to select the `ResultSet` getter). The other attributes are not used for constructor mapping.
- Records use their canonical constructor automatically.

### STATIC_FACTORY

- `factoryMethod` must be non-blank when `value` is `STATIC_FACTORY`; otherwise processing fails.
- The result class must declare **exactly one method** with the configured name. Missing methods, multiple methods with that name, non-`public`, non-`static`, abstract, parameterless, or incompatible-return methods fail processing.
- The factory method must be `public static`, non-abstract, have at least one parameter, and return the result type or a type assignable to it.
- Result values are mapped to factory parameters in parameter order, starting at position `1`, in the same way as `CONSTRUCTOR`. SQL columns must be selected in the same order; names are not used to match arguments.
- `@PropStrategy` on a factory parameter is optional; when present, only `typeCustomize` is used (to select the `ResultSet` getter). The other attributes are not used for factory mapping.
- `@ColumnMapRange` positions correspond to factory parameters in declaration order, and mapper results are passed as factory arguments.
- Works with single results, `Optional<T>`, and collection results; collection container customization follows `collectionImplementationResult`.

### SETTER

- The result class must have a no-arg constructor.
- Every field of the result class must be annotated with `@PropStrategy`; a missing annotation fails processing with `"@PropStrategy annotation must not be null"`.
- Non-ignored fields need a public setter: custom method from `PropStrategy.value()`, `set<FieldName>(fieldType)`, or fallback method named exactly as the field with matching parameter type.
- By default columns are read by name, converting the field name from camelCase to snake_case (`createdAt` → `"created_at"`). If index-based access is enabled, all mappings use 1-based sequential column indexes instead. See [`@PropStrategy`](prop-strategy.md) for the exact index-mode rules.

### BUILDER

- Builder mapping is explicit via `value = BUILDER`; `@ResultBuildStrategy` on the `@Query` method is required to select it.
- The result type must be a declared class or record without unresolved type variables or wildcards.
- Properties come from **declared non-static instance fields of the builder type**; inherited builder fields are not scanned, and result-class fields are not inspected for builder mapping. At least one declared non-static builder field must exist (a builder without fields fails processing). Builder fields annotated with `@PropStrategy(ignore = true)` are skipped. Builder fields do not need to correspond to result-class fields; internal builder fields that should not be mapped must be annotated with `ignore = true`.
- `@PropStrategy` is **optional** on builder fields. When present, `ignore`, `typeCustomize`, `resultSetIndex`, and a non-blank `value` apply to that builder field; a non-blank `value` specifies the exact builder setter method name and overrides the prefix/suffix convention. Annotations on result-class fields have no effect on builder mapping; there is no fallback to result-class annotations.
- The configured factory method (`builderFactoryMethod`, default `builder`) must exist exactly once on the result class, be `public static` and non-abstract, have no parameters, and return a public builder type. Generic factory methods are supported when they declare the same number and order of type parameters as the parameterized result type; generated code supplies explicit type arguments.
- The builder type is resolved from the factory return type (substituting generic target type arguments). It must be a public declared type with no unresolved type variables or wildcards. Its type parameters, if any, must be fully parameterized.
- The terminal method (`builderTerminalMethod`, default `build`) must have exactly one valid public, non-static, non-abstract, zero-parameter method with that name, and it must return the result type or a type assignable to it.
- For each mapped builder field the processor looks up a builder setter by name using the builder field name as the property name:
  - blank `@PropStrategy.value()`: `propertyName + suffix` when `builderSetterPrefix` is empty, otherwise `prefix + capitalize(propertyName) + suffix`;
  - non-blank `@PropStrategy.value()`: that exact method name.
- A builder setter must be a `public`, non-static, non-abstract instance method with one parameter that returns the builder type (or a type assignable to it). The parameter type must be compatible with the mapped field type (boxing allowed) unless `@PropStrategy(typeCustomize = ...)` overrides the getter type. Missing setters, incompatible signatures, and multiple compatible overloads fail processing.
- Column naming and index mode follow the same rules as setter mapping over non-ignored declared builder fields: by default read columns by name (camelCase builder field name to snake_case); index mode activates when every mapped builder field has an explicit `resultSetIndex` other than `-1`, requires minimum index `1`, and requires contiguous coverage of `1..max`.
- Generated code reads mapped values into local variables and then produces the result through one chained builder expression ending in the terminal method. Builder APIs may be hand-written or generated by another compile-time tool that is visible to `javac`; this library adds no dependency on any builder library. The processor reads the builder fields and annotations exposed by the Java compiler model and does not discover or copy annotations onto builder-generated members (for example, Lombok-generated builders).
- `@ColumnMapRange` positions correspond to the mapped builder properties in builder field declaration order (ignored fields excluded). `@FullColumnMap` bypasses builder mapping.

### SIMPLE_RESULT

- The processor selects simple-result handling automatically for simple/scalar return types and collections of simple elements.
- Simple results are read from result-set column `1` using the built-in getter for the return/element type (see [Type conversion](../features/type-conversion.md)). SQL must select the scalar value as the first column; additional columns are ignored.
- A single simple result is returned directly when a row exists. If no row exists, reference return types return `null` and primitive return types return their primitive default (`false`, `0`, `0L`, `0.0f`, `0.0d`, or `'\0'`).
- `Optional<T>` of a simple type returns `Optional.of(value)` when a row exists and `Optional.empty()` otherwise.
- A collection of simple elements loops over the rows, reads column `1` for each row, adds the value to the collection, and returns an empty collection when there are no rows.
- Explicit `@ResultBuildStrategy(SIMPLE_RESULT)` on a non-record class forces the simple-result path without building constructor, factory, or setter strategies, so `@PropStrategy`, setter, and no-arg-constructor requirements do not apply. For a class result type, reading uses `ResultSet.getObject(1, Type.class)`, which depends on driver support.
- Records use `CONSTRUCTOR` for `SIMPLE_RESULT`, `SETTER`, and omitted strategies; explicit `STATIC_FACTORY` and `BUILDER` override record constructor mapping. `SIMPLE_RESULT` on a record has no effect.
- `@FullColumnMap` bypasses simple-result handling.

## Details and limitations

- `@ResultBuildStrategy` is read only for `@Query`; putting it on `@Command` has no documented effect.
- The processor does not validate that `collectionImplementationResult` is assignable to the declared collection interface; an incompatible class fails when generated code compiles.
- Records default to `CONSTRUCTOR` because record detection takes precedence over explicit `SETTER` and `SIMPLE_RESULT`; explicit `STATIC_FACTORY` and `BUILDER` are honored for records, and the collection implementation is still used.
- Full-column mapping (`@FullColumnMap`) overrides the whole result mapping and bypasses this annotation.
- For column-by-name mapping, SQL aliases can make fields whose camelCase name does not directly convert to a SQL column name (the sample uses `SELECT id AS category_id, ...` for an indexed DTO, and standard camelCase→snake_case for field-based mapping).
- Missing public setters/no-arg constructors, multiple public constructors, missing constructor parameters, missing/invalid static factory methods, or missing/invalid builder factory, builder setters, or terminal methods produce annotation-processing errors, not runtime errors.
- Builder discovery uses only the Java compiler model (`javax.lang.model`) and reads declared instance fields of the builder type; result-class fields are never inspected for builder mapping. Lombok annotations or any specific builder-generation library are not required or referenced by generated code, and no mechanism is provided to discover or copy annotations from generated builder members.

## Related

- [`@Query`](query.md)
- [`@PropStrategy`](prop-strategy.md)
- [`@ColumnMapRange`](column-map-range.md)
- [`@FullColumnMap`](full-column-map.md)
- [`@InputParam`](input-param.md)
- [Type conversion](../features/type-conversion.md)

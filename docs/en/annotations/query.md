# `@Query`

English | [Português - Brasil](../../pt-BR/annotations/query.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.method.read.Query` marks a DAO method that executes a read query and maps the result set. It is used on methods of a `@DAO` interface or abstract class.

- `@Retention(SOURCE)`
- `@Target(METHOD)`

The generated implementation obtains a `Connection` from the DAO's `DataSource`, executes the query, maps the result, and closes the connection, statement, and result set.

## Attributes

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `String` | `""` | SQL query containing JDBC++ named parameters. Mutually exclusive with a non-blank `statementFactory`. |
| `statementFactory` | `String` | `""` | Name of a DAO method that builds and binds the `PreparedStatement`. Mutually exclusive with a non-blank `value`. |
| `packException` | `Class<? extends RuntimeException>` | `None.class` | Exception handling mode. `None.class` means the generated method declares and rethrows `SQLException`; any other class must extend `RuntimeException` and have a constructor accepting `Throwable`. |

### SQL named parameters

- `:name:` is replaced by one `?` placeholder and receives one method parameter or DTO property value.
- `:name++:` is used for a collection or array parameter. At runtime it expands to a parenthesized comma-separated list of `?` placeholders, one per element, and binds every element.
- Names use `[A-Za-z0-9_]+`.
- Parameter names are matched after converting camelCase names to snake_case. Use `@InputParam(statementField = ...)` when the SQL name must differ from the Java name.

### `statementFactory`

The referenced factory method must be a concrete instance method (abstract class) or default method (interface) declared in the DAO or a supertype. It must be `public` or `protected`, or package-private when declared in the same package as the DAO type; an interface can use a non-static `default` method. It receives exactly the annotated method parameters in order followed by a `java.sql.Connection` and returns `java.sql.PreparedStatement`. It may declare only `SQLException`, unchecked exceptions, or errors. See [Statement factory](../features/statement-factory.md) for full rules and examples.

### `packException`

`None.class` is the built-in marker; the generated method declares `throws SQLException` and catches/rethrows `SQLException`. For a custom exception, the processor verifies a constructor taking `Throwable`; the generated method catches `SQLException` and throws `new MyException(e)` without declaring `throws SQLException`.

```java
public class CustomSQLException extends RuntimeException {
    public CustomSQLException(Throwable cause) {
        super(cause);
    }
}
```

## Return types

`@Query` methods must not return `void` (`void` fails compilation during annotation processing).

- **Single object:** a class or record instance. If no row exists, the generated method returns `null` (unless `@FullColumnMap` changes mapping).
- **Simple scalar:** `String`, a primitive or wrapper, `BigDecimal`, `BigInteger`, `java.util.Date`, `UUID`, a temporal type, or an enum. The generated method reads result-set column `1`. If no row exists, reference types return `null` and primitive types return their default value.
- **`Optional<T>`:** `Optional.of(value)` when a row exists, otherwise `Optional.empty()`. This also applies to simple scalar element types.
- **Collection:** `List<T>`, `Set<T>`, `Collection<T>`, or concrete collection types. The generated method returns an empty collection when there are no rows. The default implementation is `ArrayList` for `List`/`Collection` and `HashSet` for `Set`; customize with `@ResultBuildStrategy`. Collections of simple scalar elements read column `1` for each row.

### Default mapping strategy

- **Records** use constructor mapping (`CONSTRUCTOR`) by default. Constructor parameters map sequentially to result columns 1..n, so the `SELECT` order must match the record component order.
- **Classes** use setter mapping (`SETTER`) by default. Every field needs `@PropStrategy`; see [`@PropStrategy`](prop-strategy.md).
- **Static factory mapping** is opt-in with `@ResultBuildStrategy(value = STATIC_FACTORY, factoryMethod = "...")`. The configured public static factory method maps parameters sequentially to result columns; explicit static factory mapping is also honored for records. See [`@ResultBuildStrategy`](result-build-strategy.md).
- **Builder mapping** is opt-in with `@ResultBuildStrategy(BUILDER)`. The processor discovers a public static builder factory, maps declared non-static fields of the builder type to builder setters, and calls the terminal method; naming conventions are customizable and explicit builder mapping is also honored for records. See [`@ResultBuildStrategy`](result-build-strategy.md).
- **Simple/scalar return types** are recognized automatically as simple results and read the first result-set column using the built-in getter mapping; see [`@ResultBuildStrategy`](result-build-strategy.md).

## Examples

Record result with named parameter:

```java
@DAO
public interface SelectCategoryDAO {
    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE id = :id:
            """)
    CategorySelectRecordDTO findById(long id) throws SQLException;
}
```

Class result populated by setters:

```java
@DAO
public interface SelectCategoryGenerationDAO {
    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    CategorySelectClassDTO findClassByName(String name) throws SQLException;
}
```

Optional and collection results:

```java
@Query(value = "SELECT id, name FROM categories WHERE id = :id:")
Optional<CategorySelectClassDTO> findOptionalClassById(Long id) throws SQLException;

@Query(value = "SELECT id, name FROM categories ORDER BY id")
List<CategorySelectRecordDTO> findAllRecords() throws SQLException;

@Query(value = "SELECT id, name FROM categories")
Set<CategorySelectRecordDTO> findAllRecordsAsSet() throws SQLException;
```

Scalar and collection-of-scalar results (first selected column):

```java
@Query(value = "SELECT name FROM categories WHERE id = :id:")
String findNameById(long id) throws SQLException;

@Query(value = "SELECT name FROM categories WHERE id = :id:")
Optional<String> findOptionalNameById(long id) throws SQLException;

@Query(value = "SELECT name FROM categories ORDER BY id")
List<String> findAllNames() throws SQLException;

@Query(value = "SELECT COUNT(*) FROM categories")
long countAllCategories() throws SQLException;
```

Multi-value parameter:

```java
@Query(value = """
        SELECT id,
               name,
               priority,
               created_at,
               updated_at
          FROM categories
         WHERE id IN :ids++:
         ORDER BY id
        """)
List<CategorySelectRecordDTO> findRecordsByIdsList(List<Long> ids) throws SQLException;
```

DTO parameter and `@InputParam`:

```java
@Query(value = """
        SELECT id,
               name
          FROM categories
         WHERE id = :id:
           AND name = :category_name:
        """)
CategorySelectRecordDTO findRecordByMappedFilter(CategoryFilterMappedClass filter)
        throws SQLException;
```

Packed exception:

```java
@Query(value = "SELECT id FROM categories_missing_table", packException = CustomSQLException.class)
List<CategorySelectRecordDTO> findRecordsWithPackedException();
```

Statement factory:

```java
@Query(statementFactory = "buildFindRecordByName")
CategorySelectRecordDTO findRecordByNameWithFactory(String name) throws SQLException;

default PreparedStatement buildFindRecordByName(String name, Connection connection)
        throws SQLException {
    var built = DynamicQuery.create("""
            SELECT id, name, priority, created_at, updated_at
              FROM categories
             WHERE name = :name:
            """, stmt -> stmt.setString(1, name)).build();
    return built.bind(connection.prepareStatement(built.sql()));
}
```

## Rules and limitations

- Method parameters map to SQL named parameters. A method can receive **many simple parameters** (primitives, wrappers, strings, temporal types, UUID, enums, collections/arrays of simple types) **or exactly one class/DTO/record parameter**, not both. Extra or missing parameters fail processing with validation errors.
- For a class parameter, private non-static fields are expanded recursively; `@InputParam` customizes accessor names, SQL parameter names, enum extraction, and ignored properties.
- `@ResultBuildStrategy` controls mapping for @Query methods only.
- `@FullColumnMap` bypasses `ResultBuildStrategy` and `PropStrategy` and delegates row mapping to one custom method.
- Inherited methods are not processed; only methods declared directly in the `@DAO` type are generated.
- The generated implementation uses standard JDBC only and is driver-independent.
- A query with no named parameters is executed using a `Statement` via `createStatement()`; queries with parameters use a `PreparedStatement` built from the resolved SQL.
- `@ResultSetMap` is not used by read query generation; it applies only to write generated keys.
- Scalar/simple query results read column `1`; the sample `SelectCategoryGenerationDAO` exercises `String`, `Optional<String>`, `List<String>`, and primitive `long` results. See [`@ResultBuildStrategy`](result-build-strategy.md).
- Details of named-parameter processing are also available directly through [`DynamicQuery`](../features/dynamic-query.md) and [`NamedParameterResolver`](../features/named-parameter-resolver.md).

## Related

- [`@DAO`](dao.md)
- [`@Command`](command.md)
- [`@ResultBuildStrategy`](result-build-strategy.md)
- [`@PropStrategy`](prop-strategy.md)
- [`@InputParam`](input-param.md)
- [`@FullColumnMap`](full-column-map.md)
- [`@ColumnMapRange`](column-map-range.md)
- [Statement factory](../features/statement-factory.md)
- [Dynamic query](../features/dynamic-query.md)
- [Named parameter resolver](../features/named-parameter-resolver.md)
- [Type conversion](../features/type-conversion.md)

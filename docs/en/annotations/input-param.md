# `@InputParam`

English | [Português - Brasil](../../pt-BR/annotations/input-param.md)

[Documentation index](../../README.md) · [Getting Started](../../../README.md)

## Purpose

`br.com.jdbcpp.api.input.InputParam` configures how method parameters or class/DTO properties are read and mapped to named SQL parameters in `@Query` and `@Command` statements.

- `@Retention(SOURCE)`
- `@Target({FIELD, PARAMETER})`

It can be placed on a method parameter or on a field of a class/DTO/record used as a method parameter.

## Attributes

| Attribute | Type | Default | Effect |
| --- | --- | --- | --- |
| `value` | `String` | `""` | Name of a public zero-argument accessor method that returns the property value when the property does not follow the standard getter pattern. When blank, the processor discovers an accessor automatically. |
| `ignore` | `boolean` | `false` | Excludes a class/DTO property from SQL parameter mapping. Only valid on class properties; using `ignore = true` on a direct simple method parameter is rejected during processing. |
| `statementField` | `String` | `""` | Overrides the SQL named parameter name for this parameter/property. When blank, the Java name is converted from camelCase to snake_case. |
| `enumMethodValue` | `String` | `"toString"` | For enum parameters/properties, the zero-argument method invoked to obtain the value bound to JDBC. The method must exist on the enum; its return type determines the JDBC setter. |
| `typeCustomize` | `JDBCITypeConverterEnum` | `NONE` | Overrides the JDBC `PreparedStatement` setter used to bind this parameter or class property. The enum's type string selects the setter (for example `LONG` generates `setLong`); for enums, an explicit `typeCustomize` takes precedence over the binding type inferred from `enumMethodValue`. `NONE` keeps the inferred type. |

### Accessor resolution for class properties

For private non-static fields of a class/DTO/record:

1. If `value` is non-blank, the processor uses that method name directly (it invokes `fieldAccessor()` on the parent object at runtime).
2. If `value` is blank, the processor searches public zero-argument methods with a return type exactly equal to the field type. It accepts, in priority order:
   - a method whose name equals or ignores case compared to the property name;
   - `get<Property>` or `is<Property>`;
   - any method whose name ends with the property name (case-insensitive) and has the matching return type.
3. If no matching method is found, annotation processing fails with a message that the class has no valid public method to access the property.

Record components work through their generated accessor methods (the component name matches the field name).

### Enum extraction

When the parameter/property type is an enum, the processor looks up a member method named by `enumMethodValue` (`toString` by default). The method's return type drives binding:

```java
enum CategoryTypeEnum {
    TECHNOLOGY("technology");

    private final String value;

    CategoryTypeEnum(String value) { this.value = value; }

    public String getEnumNameLowerCase() { return value; }
}
```

- `enumMethodValue = "ordinal"` binds the `int` returned by `Enum.ordinal()` using `setInt`.
- `enumMethodValue = "toString"` (default) binds the default string representation using `setString`.
- `enumMethodValue = "getEnumNameLowerCase"` invokes that method and binds its `String` return with `setString`.

## Parameter structure rules

The processor accepts two method-parameter shapes:

1. **Simple parameters only:** zero or more simple-typed parameters (primitives, wrappers, `String`, temporal types, `UUID`, enums, arrays/collections of simple types).
2. **One class/DTO/record parameter:** it must be the only method parameter. Arrays and collections of class elements are also treated as class parameter shapes.

Mixing a class parameter with other parameters, or declaring more than one class parameter, fails processing with `"A method ... must receive 1 class param or many simple type params"`.

For class parameters, only `private` non-static fields declared directly in the class are extracted, recursively for nested objects/collections/arrays. Annotating a direct simple method parameter with `ignore = true` fails with an explicit error.

Parameter validation compares statement placeholders and method parameters/DTO properties:

- Every SQL named parameter must resolve to a method parameter or DTO property.
- Every non-ignored method parameter/DTO property must be referenced by the SQL.
- Missing/unused parameters cause annotation-processing errors.

## Examples

DTO field naming and ignored fields:

```java
public class CategoryFilterMappedClass {
    private final Long id;

    @InputParam(statementField = "category_name")
    private final String name;

    @InputParam(ignore = true)
    private final String ignored;

    // constructor, getters...
}
```

Usage in a query:

```java
@Query(value = """
        SELECT id, name
          FROM categories
         WHERE id = :id:
           AND name = :category_name:
        """)
CategorySelectRecordDTO findRecordByMappedFilter(CategoryFilterMappedClass filter)
        throws SQLException;
```

Custom getter name for a DTO field:

```java
public class CategoryDto {
    @InputParam(value = "readName", statementField = "name")
    private String name;

    public String readName() {
        return name;
    }
}
```

Enum method parameter:

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertCategory(
        @InputParam(statementField = "priority", enumMethodValue = "ordinal")
        CategoryTypeEnum categoryOrder,
        @InputParam(statementField = "name")
        CategoryTypeEnum categoryName) throws SQLException;
```

Custom enum method:

```java
@Command(value = "INSERT INTO categories (name) VALUES (:name:)")
void insertCategory(
        @InputParam(statementField = "name", enumMethodValue = "getEnumNameLowerCase")
        CategoryTypeEnum category) throws SQLException;
```

Custom input type override:

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertCategory(
        String name,
        @InputParam(typeCustomize = JDBCITypeConverterEnum.LONG) Long priority) throws SQLException;
// Binds priority with setLong(2, priority) instead of setObject.
```

## Details and limitations

- **`typeCustomize` overrides setter selection only.** It selects the generated `PreparedStatement.set*` method for simple parameters, DTO properties, and enum extraction; it does not convert the bound value. The selected setter must accept the bound expression's Java type, otherwise generated source compilation fails. See [Type conversion](../features/type-conversion.md).
- **`value` on direct simple parameters:** for direct non-enum simple parameters the processor binds the parameter value itself (using `name` or `statementField`), not a custom getter. `value` is effective for class/DTO/record property accessors.
- For a DTO property that is an enum, the explicit accessor from `value` (or discovered accessor) is called, then the enum method is invoked on the returned enum.
- `statementField` is matched against the SQL named parameter names. Keep it as the exact SQL name; default names are camelCase converted to snake_case.
- `ignore = true` is only for class/DTO properties. Ignored properties are removed before SQL parameter validation.
- Parameter validation is strict; there is no option to leave unused SQL placeholders unbound.
- For custom binding of all/part of a statement, use [`@InputMap`](input-map.md) / [`@InputMapRange`](input-map.md).
- For statement factories, parameter binding is performed by the factory method, so the generated code does not apply `@InputParam` bindings (the factory receives the raw method parameters).

## Related

- [`@Query`](query.md)
- [`@Command`](command.md)
- [`@InputMap`](input-map.md)
- [`@PropStrategy`](prop-strategy.md)
- [Statement factory](../features/statement-factory.md)
- [Type conversion](../features/type-conversion.md)

## Getting Started (under construction)

English | [Português - Brasil](README.pt-BR.md)

This guide shows the minimum setup required to declare and use a JDBC++ DAO.

## Requirements

- Java 21.
- A JDBC `DataSource` and a compatible JDBC driver available at runtime.
- Annotation processing enabled in the build tool.

## Dependencies

The modules are identified by the group `br.com.jdbcpp` and version `1.0.0`. Add the API as a regular dependency and the processor to the annotation processor path.

Gradle (Kotlin DSL):

```kotlin
dependencies {
    implementation("br.com.jdbcpp:jdbc-plus-plus-api:1.0.0")
    annotationProcessor("br.com.jdbcpp:jdbc-plus-plus-processor:1.0.0")
}
```

This repository does not currently configure `maven-publish`, so the coordinates above require artifacts published/installed by your environment. When consuming the modules from a checkout of this multi-module project, use the project dependencies instead:

```kotlin
dependencies {
    implementation(project(":jdbc-plus-plus-api"))
    annotationProcessor(project(":jdbc-plus-plus-processor"))
}
```

For Maven, add `jdbc-plus-plus-api` as a dependency and `jdbc-plus-plus-processor` to `maven-compiler-plugin`'s `annotationProcessorPaths`.

## Minimal DAO

Declare the result type and an interface annotated with `@DAO`:

```java
import br.com.jdbcpp.api.DAO;
import br.com.jdbcpp.api.method.read.Query;
import br.com.jdbcpp.api.method.write.Command;
import br.com.jdbcpp.api.method.write.CommandType;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

record Category(long id, String name) {}

@DAO
public interface CategoryDao {

    @Command(
            value = "INSERT INTO categories (name) VALUES (:name:)",
            returnedDataNameOrIndex = "id"
    )
    long insert(String name) throws SQLException;

    @Query(value = "SELECT id, name FROM categories WHERE id = :id:")
    Optional<Category> findById(long id) throws SQLException;

    @Query(value = "SELECT id, name FROM categories ORDER BY id")
    List<Category> findAll() throws SQLException;

    @Command(
            value = "UPDATE categories SET name = :name: WHERE id = :id:",
            commandType = CommandType.UPDATE,
            returnRowsAffected = true
    )
    int update(long id, String name) throws SQLException;

    @Command(
            value = "DELETE FROM categories WHERE id = :id:",
            commandType = CommandType.DELETE
    )
    void delete(long id) throws SQLException;
}
```

The table used by the examples must exist in the target database with columns `id` and `name`. The record's constructor parameters map to result columns `1` and `2`, in order, so the `SELECT` column order must match the record component order.

## Generated DAO usage

The processor generates a public class named `<DaoSimpleName>Impl` in the same package. For an interface DAO, the generated class has a public constructor that receives a `DataSource`:

```java
import br.com.jdbcpp.dao.CategoryDao;
import br.com.jdbcpp.dao.CategoryDaoImpl;

DataSource dataSource = // your configured DataSource
CategoryDao categoryDao = new CategoryDaoImpl(dataSource);

long id = categoryDao.insert("Food");
Optional<Category> found = categoryDao.findById(id);
List<Category> all = categoryDao.findAll();
int updated = categoryDao.update(id, "Groceries");
categoryDao.delete(id);
```

Generated methods acquire and close the JDBC connection, statement, and result set. You only provide the `DataSource` and the target database connection configuration.

## Required setup details

- Keep `annotationProcessor(project(":jdbc-plus-plus-processor"))` or the equivalent processor artifact on the annotation processor path. No generated files are edited manually.
- `@DAO` accepts interfaces and abstract classes. An abstract class must also declare a `protected final DataSource` field and a `public` or `protected` constructor with a `DataSource` parameter. The generated subclass extends the abstract class and forwards its constructor parameters. For example:

```java
@DAO
public abstract class CategoryDao {

    protected final DataSource dataSource;

    public CategoryDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Query(value = "SELECT id, name FROM categories WHERE id = :id:")
    public abstract Optional<Category> findById(long id) throws SQLException;
}
```

Instantiate it as `new CategoryDaoImpl(dataSource)`.

- SQL named parameters use `:name:` for one value and `:name++:` for a collection or array expanded to a parenthesized list of placeholders. Method parameters are bound to these names, and DTO properties are mapped with `@InputParam` when customization is needed.
- By default a `@Query` method throwing `SQLException` declares the same exception. Use `packException` to wrap `SQLException` in a custom runtime exception, or `statementFactory` when SQL and binding must be built manually.

Full annotation and feature documentation is available in [docs/README.md](docs/README.md).

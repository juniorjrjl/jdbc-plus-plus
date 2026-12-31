# JDBC ++

English | [Português - Brasil](README.pt-BR.md)

## What is JDBC ++

JDBC ++ is a Java library that uses an [annotation processor](https://docs.oracle.com/en/java/javase/21/docs/specs/man/javac.html#annotation-processing) to generate Java code using JDBC, with the goal of simplifying the creation of the interface between the Java project and the database. Project highlights include:
 * The generated code is based on the JDBC contract (`java.sql` package), so the library is agnostic to the implementation;
 * The ability to customize parts of methods to use features of the implementation used in your project without violating the library's principle of generating implementation-independent code;
 * Generation of plain JDBC code, with no use of reflection when executing database operations.

This guide shows the minimum setup required to declare and use a JDBC++ DAO.

## Requirements

- Java 21.
- A JDBC implementation imported into the project according to the chosen database.
- Annotation Processor enabled in the build tool.

## Dependencies

The modules are identified by the group `io.github.juniorjrjl`. Add the API as a regular dependency and the processor to the annotation processor path.

Gradle (Kotlin DSL):

```kotlin
dependencies {
    implementation("io.github.juniorjrjl:jdbc-plus-plus-api:0.0.1")
    annotationProcessor("io.github.juniorjrjl:jdbc-plus-plus-processor:0.0.1")
}
```

Gradle (Groovy DSL):

```groovy
dependencies {
    implementation 'io.github.juniorjrjl:jdbc-plus-plus-api:0.0.1'
    annotationProcessor 'io.github.juniorjrjl:jdbc-plus-plus-processor:0.0.1'
}
```

Maven:

```xml
<dependencies>
    <dependency>
        <groupId>io.github.juniorjrjl</groupId>
        <artifactId>jdbc-plus-plus-api</artifactId>
        <version>0.0.1</version>
    </dependency>

    <dependency>
        <groupId>io.github.juniorjrjl</groupId>
        <artifactId>jdbc-plus-plus-processor</artifactId>
        <version>0.0.1</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
<plugins>
    <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-compiler-plugin</artifactId>
        <executions>
            <execution>
                <id>default-compile</id>
                <phase>compile</phase>
                <goals>
                    <goal>compile</goal>
                </goals>
                <configuration>
                    <annotationProcessorPaths>
                        <path>
                            <groupId>io.github.juniorjrjl</groupId>
                            <artifactId>jdbc-plus-plus-processor</artifactId>
                            <version>0.0.1</version>
                        </path>
                    </annotationProcessorPaths>
                </configuration>
            </execution>
        </executions>
    </plugin>
</plugins>
```

For Maven, add `jdbc-plus-plus-api` as a dependency and `jdbc-plus-plus-processor` to the `maven-compiler-plugin`'s `annotationProcessorPaths`.

## Minimal DAO

To get started, create an interface annotated with `@DAO` and define read (`@Query`) or write (`@Command`) methods:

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

    @Command(value = "INSERT INTO categories (name) VALUES (:name:)",
            returnedDataNameOrIndex = "id")
    long insert(String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name
              FROM categories
             WHERE id = :id:
            """)
    Optional<Category> findById(long id) throws SQLException;

    @Query(value = """
            SELECT id,
                   name
              FROM categories
             ORDER BY id
            """)
    List<Category> findAll() throws SQLException;

    @Command(value = "UPDATE categories SET name = :name: WHERE id = :id:",
            commandType = CommandType.UPDATE,
            returnRowsAffected = true)
    int update(long id, String name) throws SQLException;

    @Command(value = "DELETE FROM categories WHERE id = :id:",
            commandType = CommandType.DELETE)
    void delete(long id) throws SQLException;
}
```

Assume a compatible table exists in your database for the statements defined above. The generated code uses the input and output parameters defined in the methods to generate an implementation that satisfies the declared contract. Note that for read methods, the column order in the `SELECT` statement is the order used to pass values to the constructor.

## Generated DAO usage

The processor generates a public class named `<DaoSimpleName>Impl` in the same package. For an interface DAO, the generated class has a public constructor that receives a `DataSource`:

```java
import br.com.jdbcpp.dao.CategoryDao;
import br.com.jdbcpp.dao.CategoryDaoImpl;
import javax.sql.DataSource;

DataSource dataSource = // provide an implementation of `javax.sql.DataSource`
// generated classes have the `Impl` suffix and a constructor that expects the DataSource
CategoryDao categoryDao = new CategoryDaoImpl(dataSource);

long id = categoryDao.insert("Food");
Optional<Category> found = categoryDao.findById(id);
List<Category> all = categoryDao.findAll();
int updated = categoryDao.update(id, "Groceries");
categoryDao.delete(id);
```

Generated methods acquire and close the JDBC connection, statement, and result set. You only provide the `DataSource` and the target database connection configuration.

## Abstract classes

You can also work with abstract classes; in that case, you must provide a constructor that expects a `DataSource` and declare a `protected` `dataSource` field.

```java
@DAO
public abstract class CategoryDao {

    protected final DataSource dataSource;

    public CategoryDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Query(value = """
            SELECT id,
                   name
              FROM categories
             WHERE id = :id:""")
    public abstract Optional<Category> findById(long id) throws SQLException;
}
```

Instantiate it as `new CategoryDaoImpl(dataSource)`.

Full annotation and feature documentation is available in [docs/README.md](docs/README.md).

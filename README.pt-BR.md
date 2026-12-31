# JDBC ++

[English](README.md) | Português - Brasil

## O que é o JDBC ++

JDBC ++ é uma biblioteca Java que usa [annotation processor](https://docs.oracle.com/en/java/javase/21/docs/specs/man/javac.html#annotation-processing) para gerar código Java usando JDBC. Com o objetivo de facilitar a criação de interface entre o projeto Java que se comunica com o banco de dados. Podemos destacar como características do projeto:
 * O código gerado é baseado no contrato do JDBC (package java.sql), dessa forma a biblioteca é agnóstica à implementação;
 * Possibilidade de customização de partes dos métodos para uso de features da implementação usada sem violar o princípio da biblioteca de gerar código independente da implementação;
 * Geração de código puro JDBC, sem uso de reflection na execução das operações do banco de dados


Este guia mostra a configuração mínima necessária para declarar e usar um DAO JDBC++.

## Requisitos

- Java 21.
- Uma implementação do JDBC importada no projeto de acordo com o banco escolhido
- Annotation Processor habilitado na ferramenta de build.

## Dependências

Os módulos são identificados pelo grupo `io.github.juniorjrjl`. Adicione a API como dependência comum e o processador ao caminho de annotation processors.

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

No Maven, adicione `jdbc-plus-plus-api` como dependência e `jdbc-plus-plus-processor` em `annotationProcessorPaths` do `maven-compiler-plugin`.

## DAO mínimo

Para começar a usar basta criar uma interface anotado com @DAO e definir métodos de leitura (`@Query`) ou escrita (`@Command`)@DAO`:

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

Considere que temos uma tabela em nosso banco de dados compatível com os statements definidos acima. O código gerado irá considerar os parâmetros de entrada e saída definidos nos métodos para gerar a implementação que atenda corretamente o contrato definido. Importante destacar que nos métodos de leitura a ordem das colunas no SELECT é a ordem usada para passar os valores ao construtor.

## Uso do DAO gerado

O processador gera uma classe pública chamada `<NomeSimplesDoDao>Impl` no mesmo pacote. Para um DAO interface, a classe gerada possui um construtor público que recebe um `DataSource`:

```java
import br.com.jdbcpp.dao.CategoryDao;
import br.com.jdbcpp.dao.CategoryDaoImpl;
import javax.sql.DataSource;

DataSource dataSource =  // forneça uma implementação de `javax.sql.DataSource`
// as classes geradas terão o sufixo `Impl` e um construtor que espera o DataSource
CategoryDao categoryDao = new CategoryDaoImpl(dataSource); 

long id = categoryDao.insert("Food");
Optional<Category> found = categoryDao.findById(id);
List<Category> all = categoryDao.findAll();
int updated = categoryDao.update(id, "Groceries");
categoryDao.delete(id);
```

Os métodos gerados obtêm e fecham a conexão JDBC, o statement e o result set. Você fornece apenas o `DataSource` e a configuração de conexão com o banco de destino.

## Classes Abstratas

Também é possível trabalhar usando classes abstratas, nesse caso você deve fornecer um construtor que receba um DataSource e declare um campo protected dataSource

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

Instancie como `new CategoryDaoImpl(dataSource)`.

A documentação completa de anotações e recursos está disponível em [docs/README.pt-BR.md](docs/README.pt-BR.md).

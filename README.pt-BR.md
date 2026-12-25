# Primeiros Passos (em construção)

[English](README.md) | Português

Este guia mostra a configuração mínima necessária para declarar e usar um DAO JDBC++.

## Requisitos

- Java 21.
- Um `DataSource` JDBC e um driver JDBC compatível disponíveis em tempo de execução.
- Processamento de anotações habilitado na ferramenta de build.

## Dependências

Os módulos são identificados pelo grupo `br.com.jdbcpp` e versão `1.0.0`. Adicione a API como dependência comum e o processador ao caminho de processamento de anotações.

Gradle (Kotlin DSL):

```kotlin
dependencies {
    implementation("br.com.jdbcpp:jdbc-plus-plus-api:1.0.0")
    annotationProcessor("br.com.jdbcpp:jdbc-plus-plus-processor:1.0.0")
}
```

Este repositório não configura atualmente `maven-publish`, portanto as coordenadas acima exigem artefatos publicados/instalados pelo seu ambiente. Ao consumir os módulos a partir de um checkout deste projeto multi-módulo, use as dependências de projeto:

```kotlin
dependencies {
    implementation(project(":jdbc-plus-plus-api"))
    annotationProcessor(project(":jdbc-plus-plus-processor"))
}
```

No Maven, adicione `jdbc-plus-plus-api` como dependência e `jdbc-plus-plus-processor` em `annotationProcessorPaths` do `maven-compiler-plugin`.

## DAO mínimo

Declare o tipo de resultado e uma interface anotada com `@DAO`:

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

A tabela usada pelos exemplos deve existir no banco de dados de destino com as colunas `id` e `name`. Os parâmetros do construtor do record são mapeados para as colunas de resultado `1` e `2`, em ordem, portanto a ordem das colunas no `SELECT` deve corresponder à ordem dos componentes do record.

## Uso do DAO gerado

O processador gera uma classe pública chamada `<NomeSimplesDoDao>Impl` no mesmo pacote. Para um DAO interface, a classe gerada possui um construtor público que recebe um `DataSource`:

```java
import br.com.jdbcpp.dao.CategoryDao;
import br.com.jdbcpp.dao.CategoryDaoImpl;

DataSource dataSource = // seu DataSource configurado
CategoryDao categoryDao = new CategoryDaoImpl(dataSource);

long id = categoryDao.insert("Food");
Optional<Category> found = categoryDao.findById(id);
List<Category> all = categoryDao.findAll();
int updated = categoryDao.update(id, "Groceries");
categoryDao.delete(id);
```

Os métodos gerados obtêm e fecham a conexão JDBC, o statement e o result set. Você fornece apenas o `DataSource` e a configuração de conexão com o banco de destino.

## Detalhes da configuração obrigatória

- Mantenha `annotationProcessor(project(":jdbc-plus-plus-processor"))` ou o artefato equivalente do processador no caminho de processamento de anotações. Nenhum arquivo gerado é editado manualmente.
- `@DAO` aceita interfaces e classes abstratas. Uma classe abstrata também deve declarar um campo `protected final DataSource` e um construtor `public` ou `protected` com parâmetro `DataSource`. A subclasse gerada estende a classe abstrata e repassa os parâmetros do construtor. Exemplo:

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

Instancie como `new CategoryDaoImpl(dataSource)`.

- Parâmetros SQL nomeados usam `:name:` para um único valor e `:name++:` para uma coleção ou array expandido em uma lista de placeholders entre parênteses. Os parâmetros do método são vinculados a esses nomes, e propriedades de DTO são mapeadas com `@InputParam` quando for necessário personalizar.
- Por padrão, um método `@Query` que lança `SQLException` declara a mesma exceção. Use `packException` para encapsular `SQLException` em uma exceção runtime personalizada, ou `statementFactory` quando o SQL e a vinculação precisarem ser construídos manualmente.

A documentação completa de anotações e recursos está disponível em [docs/README.pt-BR.md](docs/README.pt-BR.md).

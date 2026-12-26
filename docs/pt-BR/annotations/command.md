# `@Command`

[English](../../en/annotations/command.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.method.write.Command` marca um método DAO que executa uma operação de escrita (`INSERT`, `UPDATE` ou `DELETE`). É aplicada em métodos de uma interface ou classe abstrata `@DAO`.

- `@Retention(SOURCE)`
- `@Target(METHOD)`

A implementação gerada obtém uma `Connection` do `DataSource` do DAO, prepara e executa o statement, opcionalmente mapeia chaves geradas ou linhas afetadas, e fecha todos os recursos.

## Atributos

| Atributo                  | Tipo                                | Padrão       | Efeito                                                                                                                                                                                                                                                                                          |
|---------------------------|-------------------------------------|--------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `value`                   | `String`                            | `""`         | Statement SQL com parâmetros nomeados JDBC++ (`:name:`, `:name++:`). Mutuamente exclusivo com `statementFactory` não vazio.                                                                                                                                                                     |
| `statementFactory`        | `String`                            | `""`         | Nome de um método DAO que constrói e vincula o `PreparedStatement`. Mutuamente exclusivo com `value` não vazio. Não pode ser combinado com `@InputMap` ou `@InputMapRange`.                                                                                                                     |
| `commandType`             | `CommandType`                       | `INSERT`     | Tipo de operação: `INSERT`, `UPDATE` ou `DELETE`.                                                                                                                                                                                                                                               |
| `returnRowsAffected`      | `boolean`                           | `false`      | Retorna o número de linhas afetadas. Exige tipo de retorno `int`, `Integer`, `long` ou `Long`.                                                                                                                                                                                                  |
| `returnedDataNameOrIndex` | `String[]`                          | `{}`         | Nome(s) ou índice(s) da coluna de chave gerada passados ao `prepareStatement` para métodos INSERT. Se todas as entradas forem numéricas, o código gerado usa `new int[]{...}`; senão usa `new String[]{...}`. (**IMPORTANTE: verificar compatibilidade da implementação usada em seu projeto**) |
| `packException`           | `Class<? extends RuntimeException>` | `None.class` | Modo de tratamento de exceção: `None.class` usa `throws SQLException`; uma classe personalizada exige construtor que aceite `Throwable` e é instanciada no catch gerado.                                                                                                                        |
| `typeCustomize`           | `JDBCITypeConverterEnum`            | `NONE`       | Sobrescreve o tipo de getter JDBC usado para ler a coluna 1 de chave gerada em retornos diretos de INSERT.                                                                                                                                                                                      |

### Parâmetros nomeados SQL

Aplicam-se as mesmas convenções de `@Query`: `:name:` para valor único, `:name++:` para expansão de coleção/array em lista entre parênteses, e correspondência camelCase→snake_case nos nomes de parâmetros. Use `@InputParam(statementField = ...)` para sobrescrever o nome SQL.

### `returnedDataNameOrIndex`

Para métodos INSERT que retornam chave gerada, o processador prepara o statement com opções de chaves geradas:

- `returnedDataNameOrIndex = "id"` produz `prepareStatement(sql, new String[]{"id"})`.
- `returnedDataNameOrIndex = "1"` produz `prepareStatement(sql, new int[]{1})`.
- O array pode conter várias entradas; todas devem ser numéricas para `int[]`, caso contrário todas são tratadas como nomes de coluna. Arrays mistos numérico/string viram `String[]`.
- O Javadoc da API pública observa que PostgreSQL funciona apenas com configuração por nome de coluna; use nomes de coluna com PostgreSQL.
- Na implementação atual apenas `INSERT` encaminha este atributo ao preparo do statement. Os geradores de `UPDATE` e `DELETE` não solicitam chaves geradas.

### `typeCustomize`

Usado com `@Command` em métodos INSERT que retornam chave gerada diretamente (sem `@FullColumnMap` ou `@ResultSetMap`). O tipo selecionado de `JDBCITypeConverterEnum` sobrescreve o getter `ResultSet` usado para a coluna 1 de chave gerada. Os valores disponíveis estão em [Conversão de tipos](../features/type-conversion.md).

## Regras de tipo de retorno

O processador valida tipos de retorno conforme a operação:

| Configuração                                       | Tipos de retorno permitidos                                                                      | Comportamento gerado                                                                                                                 |
|----------------------------------------------------|--------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------|
| `returnRowsAffected = true` (INSERT/UPDATE/DELETE) | `int`, `Integer`, `long`, `Long`                                                                 | Retorna o valor de `stmt.executeUpdate()`.                                                                                           |
| `INSERT`, `returnRowsAffected = false`, `void`     | `void`                                                                                           | Executa o update e retorna.                                                                                                          |
| `INSERT`, `returnRowsAffected = false`, não void   | Qualquer tipo legível via JDBC pelo processador/gerador (o sample usa `long`, `Integer`, `UUID`) | Executa update, chama `getGeneratedKeys()`, mapeia a coluna 1 (ou delega para `@FullColumnMap` / `@ResultSetMap`) e retorna o valor. |
| `UPDATE`, `returnRowsAffected = false`             | `void` é permitido; o validador também aceita o tipo da classe recebida                          | `void` executa e retorna. Código gerado não void usa o caminho de chaves geradas; veja limitações.                                   |
| `DELETE`, `returnRowsAffected = false`             | Apenas `void` (a menos que `@FullColumnMap` ignore essa verificação)                             | Executa o delete e retorna.                                                                                                          |

Detalhes do tratamento de chaves geradas:

- Após `stmt.executeUpdate()`, o código gerado abre `try (var generatedKeys = stmt.getGeneratedKeys())`.
- Se `generatedKeys.next()` for verdadeiro, mapeia a coluna `1` usando o getter JDBC do tipo de retorno (ou `typeCustomize`, `@FullColumnMap` ou `@ResultSetMap`).
- Se não existir linha de chave gerada, lança `IllegalStateException("Generated keys not found")`.

### `packException`

`None.class` (padrão) faz o método gerado declarar `throws SQLException` e relançar `SQLException`. Uma subclasse personalizada de `RuntimeException` deve declarar construtor que aceite `Throwable`; o método gerado captura `SQLException` e lança `new MinhaExcecao(e)`, sem declarar `throws SQLException`.

```java
public class CustomSQLException extends RuntimeException {
    public CustomSQLException(Throwable cause) {
        super(cause);
    }
}
```

## Exemplos

Insert com linhas afetadas:

```java
@Command(value = "INSERT INTO categories (name) VALUES (:name:)", returnRowsAffected = true)
int insertCategory(String name) throws SQLException;
```

Insert retornando chave gerada:

```java
@Command(value = """
        INSERT INTO categories (name, created_at, updated_at)
        VALUES (:name:, :createdAt:, :updatedAt:)
        """, returnedDataNameOrIndex = "id")
long insertAndReturnId(String name, OffsetDateTime createdAt, OffsetDateTime updatedAt)
        throws SQLException;
```

Insert retornando chave gerada por índice:

```java
@Command(value = "INSERT INTO categories (name) VALUES (:name:)", returnedDataNameOrIndex = "1")
Integer insertAndReturnIdByIndex(String name) throws SQLException;
```

Update com linhas afetadas e tipo `UPDATE`:

```java
@Command(value = """
        UPDATE categories
           SET name = :name:,
               priority = :priority:
         WHERE id = :id:
        """, commandType = UPDATE, returnRowsAffected = true)
int updateCategory(String name, long priority, long id) throws SQLException;
```

Delete:

```java
@Command(value = "DELETE FROM categories WHERE id = :id:", commandType = DELETE)
void deleteById(Long id) throws SQLException;

@Command(value = "DELETE FROM categories WHERE id IN :ids++:",
         commandType = DELETE, returnRowsAffected = true)
int deleteByIds(List<Long> ids) throws SQLException;
```

Entrada DTO com `@InputParam`:

```java
@Command(value = """
        INSERT INTO categories (name, created_at, updated_at)
        VALUES (:name:, :createdAt:, :updatedAt:)
        """, returnedDataNameOrIndex = "id")
long insertFromDto(CategoryDTO dto) throws SQLException;
```

Exceção encapsulada:

```java
@Command(value = "INSERT INTO categories_missing_table (name) VALUES (:name:)",
         packException = CustomSQLException.class)
void insertWithPackedException(String name);
```

Fábrica de statement:

```java
@Command(statementFactory = "buildInsertWithFactory", returnedDataNameOrIndex = "id")
long insertWithFactory(String name, long priority) throws SQLException;

default PreparedStatement buildInsertWithFactory(String name, long priority,
                                                 Connection connection) throws SQLException {
    var built = DynamicQuery.create("""
            INSERT INTO categories (name, priority)
            VALUES (:name:, :priority:)
            """, stmt -> {
        stmt.setString(1, name);
        stmt.setLong(2, priority);
    }).build();
    return built.bind(connection.prepareStatement(built.sql(), new String[]{"id"}));
}
```

Mapeador personalizado de chave gerada com `@FullColumnMap`:

```java
@Command(value = """
        INSERT INTO categories (name, created_at, updated_at)
        VALUES (:name:, :createdAt:, :updatedAt:)
        """, returnedDataNameOrIndex = "id")
@FullColumnMap("mapGeneratedId")
long insertAndMapId(String name, OffsetDateTime createdAt, OffsetDateTime updatedAt)
        throws SQLException;

default long mapGeneratedId(ResultSet rs) throws SQLException {
    return rs.getLong(1);
}
```

## Regras e limitações

- Exatamente um parâmetro classe/DTO/record **ou** vários parâmetros simples podem ser declarados; com parâmetro classe ele deve ser o único parâmetro. Todo parâmetro SQL deve ter parâmetro do método/propriedade DTO correspondente e todo parâmetro do método/propriedade DTO não ignorado deve ser usado pelo SQL.
- `@ResultBuildStrategy`, `@ColumnMapRange` e `@PropStrategy` configuram mapeamento de leitura e não são usados em resultados de escrita; o mapeamento personalizado de escrita usa `@FullColumnMap` e `@ResultSetMap`.
- `@InputMap` e `@InputMapRange` personalizam a vinculação de parâmetros do statement mas não podem ser combinados com `statementFactory`.
- `@FullColumnMap` não pode ser combinado com `@ColumnMapRange` ou `@ResultSetMap`; com `@FullColumnMap`, `returnRowsAffected = true` e retorno `void` são rejeitados.
- Um `UPDATE` não void sem `returnRowsAffected` é aceito pela validação quando retorna o tipo da classe recebida, mas `UpdateMethodGenerator` não encaminha `returnedDataNameOrIndex` ao `prepareStatement` e a geração usa mapeamento de chaves geradas. O sample usa apenas `void` ou `returnRowsAffected = true` para updates; trate updates não void sem linhas afetadas como não verificados/limitados.
- `DELETE` aceita apenas `void` a menos que `@FullColumnMap` esteja presente; use `returnRowsAffected = true` para contagem de linhas afetadas.
- Quando nenhum `returnedDataNameOrIndex` explícito é configurado, o statement é preparado sem opções de chaves geradas; o comportamento de `getGeneratedKeys()` então depende do driver JDBC.
- `typeCustomize` afeta apenas a leitura direta de chave gerada em INSERT; não altera vínculo de parâmetros nem mapeadores `@FullColumnMap`/`@ResultSetMap`.
- Para métodos fábrica, a própria fábrica deve preparar o statement com a configuração de chaves geradas necessária.

## Relacionados

- [`@DAO`](dao.md)
- [`@Query`](query.md)
- [`@InputParam`](input-param.md)
- [`@InputMap`](input-map.md)
- [`@InputMapRange`](input-map.md)
- [`@ResultSetMap`](result-set-map.md)
- [`@FullColumnMap`](full-column-map.md)
- [Fábrica de statement](../features/statement-factory.md)
- [Consulta dinâmica](../features/dynamic-query.md)
- [Conversão de tipos](../features/type-conversion.md)

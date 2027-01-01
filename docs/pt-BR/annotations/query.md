# `@Query`

[English](../../en/annotations/query.md) | Português

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.method.read.Query` marca um método DAO que executa uma consulta de leitura e mapeia o result set. É usada em métodos de uma interface ou classe abstrata `@DAO`.

- `@Retention(SOURCE)`
- `@Target(METHOD)`

A implementação gerada obtém uma `Connection` do `DataSource` do DAO, executa a consulta, mapeia o resultado e fecha conexão, statement e result set.

## Atributos

| Atributo           | Tipo                                | Padrão       | Efeito                                                                                                                                                                                                      |
|--------------------|-------------------------------------|--------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `value`            | `String`                            | `""`         | Consulta SQL com parâmetros nomeados JDBC++. Mutuamente exclusivo com `statementFactory` não vazio.                                                                                                         |
| `statementFactory` | `String`                            | `""`         | Nome de um método DAO que constrói e vincula o `PreparedStatement`. Mutuamente exclusivo com `value` não vazio.                                                                                             |
| `packException`    | `Class<? extends RuntimeException>` | `None.class` | Modo de tratamento de exceção. `None.class` significa que o método gerado declara e relança `SQLException`; qualquer outra classe deve estender `RuntimeException` e ter construtor que aceite `Throwable`. |

### Parâmetros nomeados SQL

- `:name:` é substituído por um placeholder `?` e recebe um parâmetro de método ou valor de propriedade do DTO.
- `:name++:` é usado para parâmetro de coleção ou array. Em tempo de execução expande para uma lista de `?` entre parênteses, separada por vírgulas, um por elemento, e vincula cada elemento.
- Nomes usam `[A-Za-z0-9_]+`.
- Os nomes dos parâmetros são comparados após converter camelCase para snake_case. Use `@InputParam(statementField = ...)` quando o nome SQL precisar diferir do nome Java.

### `statementFactory`

O factory method referenciado deve ser um método de instância concreto (classe abstrata) ou default (interface) declarado no DAO ou em um supertipo. Deve ser `public` ou `protected`, ou package-private quando declarado no mesmo pacote do tipo DAO; uma interface pode usar um método `default` não estático. Ele recebe exatamente os parâmetros do método anotado, na ordem, seguidos por um `java.sql.Connection`, e retorna `java.sql.PreparedStatement`. Pode declarar apenas `SQLException`, exceções unchecked ou errors. Consulte [Statement factory](../features/statement-factory.md) para regras completas e exemplos.

### `packException`

`None.class` é o marcador interno; o método gerado declara `throws SQLException` e captura/relança `SQLException`. Para uma exceção personalizada, o processador verifica um construtor que receba `Throwable`; o método gerado captura `SQLException` e lança `new MinhaExcecao(e)` sem declarar `throws SQLException`.

```java
public class CustomSQLException extends RuntimeException {
    public CustomSQLException(Throwable cause) {
        super(cause);
    }
}
```

## Tipos de retorno

Métodos `@Query` não podem retornar `void` (`void` falha na compilação durante o processamento de anotações).

- **Objeto único:** instância de classe ou record. Se não existir linha, o método gerado retorna `null` (a menos que `@FullColumnMap` altere o mapeamento).
- **Escalar simples:** `String`, primitivo ou wrapper, `BigDecimal`, `BigInteger`, `java.util.Date`, `UUID`, tipo temporal ou enum. O método gerado lê a coluna `1` do result set. Se não existir linha, tipos de referência retornam `null` e tipos primitivos retornam o valor padrão.
- **`Optional<T>`:** `Optional.of(valor)` quando existe linha, senão `Optional.empty()`. Isso também vale para tipos escalares simples.
- **Coleção:** `List<T>`, `Set<T>`, `Collection<T>` ou tipos concretos de coleção. O método gerado retorna coleção vazia quando não há linhas. A implementação padrão é `ArrayList` para `List`/`Collection` e `HashSet` para `Set`; personalize com `@ResultBuildStrategy`. Coleções de elementos escalares simples leem a coluna `1` de cada linha.

### Estratégia de mapeamento padrão

- **Records** usam mapeamento por construtor (`CONSTRUCTOR`) por padrão. Os parâmetros do construtor mapeiam sequencialmente para as colunas de resultado 1..n, portanto a ordem do `SELECT` deve corresponder à ordem dos componentes do record.
- **Classes** usam mapeamento por setter (`SETTER`) por padrão. Todo campo precisa de `@PropStrategy`; veja [`@PropStrategy`](prop-strategy.md).
- **Mapeamento por fábrica estática** é opt-in com `@ResultBuildStrategy(value = STATIC_FACTORY, factoryMethod = "...")`. O método estático público de fábrica configurado mapeia parâmetros sequencialmente para as colunas de resultado; o mapeamento explícito por fábrica estática também é respeitado em records. Veja [`@ResultBuildStrategy`](result-build-strategy.md).
- **Mapeamento por builder** é opt-in com `@ResultBuildStrategy(BUILDER)`. O processador descobre uma fábrica estática pública de builder, mapeia os campos não estáticos declarados do tipo builder para setters do builder e chama o método terminal; as convenções de nome são personalizáveis e o mapeamento explícito por builder também é respeitado em records. Veja [`@ResultBuildStrategy`](result-build-strategy.md).
- **Tipos de retorno simples/escalares** são reconhecidos automaticamente como resultados simples e leem a primeira coluna do result set usando o mapeamento interno de getters; veja [`@ResultBuildStrategy`](result-build-strategy.md).

## Exemplos

Resultado record com parâmetro nomeado:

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

Resultado classe populado por setters:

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

Resultados Optional e coleção:

```java
@Query(value = "SELECT id, name FROM categories WHERE id = :id:")
Optional<CategorySelectClassDTO> findOptionalClassById(Long id) throws SQLException;

@Query(value = "SELECT id, name FROM categories ORDER BY id")
List<CategorySelectRecordDTO> findAllRecords() throws SQLException;

@Query(value = "SELECT id, name FROM categories")
Set<CategorySelectRecordDTO> findAllRecordsAsSet() throws SQLException;
```

Resultados escalares e coleção de escalares (primeira coluna selecionada):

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

Parâmetro multi-valor:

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

Parâmetro DTO e `@InputParam`:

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

Exceção encapsulada:

```java
@Query(value = "SELECT id FROM categories_missing_table", packException = CustomSQLException.class)
List<CategorySelectRecordDTO> findRecordsWithPackedException();
```

Fábrica de statement:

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

## Regras e limitações

- Parâmetros do método mapeiam para parâmetros nomeados SQL. Um método pode receber **vários parâmetros simples** (primitivos, wrappers, strings, tipos temporais, UUID, enums, coleções/arrays de tipos simples) **ou exatamente um parâmetro classe/DTO/record**, não ambos. Parâmetros extras ou ausentes falham no processamento com erros de validação.
- Para parâmetro classe, campos privados não estáticos são expandidos recursivamente; `@InputParam` personaliza nomes de acesso, nomes de parâmetros SQL, extração de enum e propriedades ignoradas.
- `@ResultBuildStrategy` controla o mapeamento apenas para métodos @Query.
- `@FullColumnMap` ignora `ResultBuildStrategy` e `PropStrategy` e delega o mapeamento da linha para um método personalizado.
- Métodos herdados não são processados; apenas métodos declarados diretamente no tipo `@DAO` são gerados.
- A implementação gerada usa apenas JDBC padrão e é independente do driver.
- Uma consulta sem parâmetros nomeados é executada usando um `Statement` via `createStatement()`; consultas com parâmetros usam `PreparedStatement` construído a partir do SQL resolvido.
- `@ResultSetMap` não é usado na geração de consultas de leitura; aplica-se apenas a chaves geradas em escrita.
- Resultados simples/escalares de consulta leem a coluna `1`; o `SelectCategoryGenerationDAO` do sample exercita resultados `String`, `Optional<String>`, `List<String>` e `long` primitivo. Veja [`@ResultBuildStrategy`](result-build-strategy.md).
- Os detalhes do processamento de parâmetros nomeados também estão disponíveis diretamente em [`DynamicQuery`](../features/dynamic-query.md) e [`NamedParameterResolver`](../features/named-parameter-resolver.md).

## Relacionados

- [`@DAO`](dao.md)
- [`@Command`](command.md)
- [`@ResultBuildStrategy`](result-build-strategy.md)
- [`@PropStrategy`](prop-strategy.md)
- [`@InputParam`](input-param.md)
- [`@FullColumnMap`](full-column-map.md)
- [`@ColumnMapRange`](column-map-range.md)
- [Fábrica de statement](../features/statement-factory.md)
- [Consulta dinâmica](../features/dynamic-query.md)
- [Resolvedor de parâmetros nomeados](../features/named-parameter-resolver.md)
- [Conversão de tipos](../features/type-conversion.md)

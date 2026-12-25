# `@DAO`

[English](../../en/annotations/dao.md) | Português

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.DAO` marca uma interface ou classe abstrata cuja implementação é gerada pelo processador de anotações.

- `@Retention(SOURCE)`
- `@Target(TYPE)`
- Não possui atributos.

O processador gera uma classe pública chamada `<NomeSimplesDoDao>Impl` no mesmo pacote. A classe gerada implementa a interface anotada ou estende a classe abstrata anotada.

## Onde é usada

Aplique `@DAO` na própria declaração do tipo DAO:

```java
@DAO
public interface CategoryDao {
    // métodos @Query / @Command
}
```

Um DAO deve declarar pelo menos um método anotado com `@Query` ou `@Command`. O processador coleta apenas os métodos `@Query` e `@Command` declarados diretamente no tipo anotado; métodos herdados não são gerados.

## Regras por tipo de DAO

### DAO como interface

Uma interface não precisa de campo ou construtor de `DataSource`. A implementação gerada possui:

- um campo `private final javax.sql.DataSource dataSource`;
- um construtor público `public <NomeSimplesDoDao>Impl(DataSource dataSource)`;
- um método de implementação para cada método `@Query` ou `@Command`.

```java
@DAO
public interface InsertCategoryDAO {
    @Command(value = "DELETE FROM categories WHERE id = :id:")
    void deleteById(Long id) throws SQLException;
}
```

### DAO como classe abstrata

Uma classe abstrata é aceita somente quando:

1. é declarada `abstract`;
2. contém um campo `protected final` cujo tipo seja exatamente `javax.sql.DataSource` (o nome do campo não é fixo);
3. contém um construtor `public` ou `protected` com um parâmetro `DataSource`.

A classe gerada possui um construtor público com os mesmos parâmetros do construtor correspondente e chama `super(...)`. Se o construtor tiver vários parâmetros, o construtor gerado replica todos eles. O processador usa o parâmetro de tipo `DataSource` do construtor nas chamadas JDBC geradas.

```java
@DAO
public abstract class SelectCategoryDAO {

    protected final DataSource dataSource;

    public SelectCategoryDAO(final DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Query(value = "SELECT id, name FROM categories WHERE id = :id:")
    public abstract CategorySelectRecordDTO findById(final long id) throws SQLException;
}
```

Instancie a implementação gerada da mesma forma:

```java
SelectCategoryDAO categoryDao = new SelectCategoryDAOImpl(dataSource);
```

## Gerenciamento de recursos gerado

Os métodos DAO gerados obtêm uma `Connection` JDBC a partir do `DataSource`, preparam e executam o statement, mapeiam os resultados quando aplicável e fecham conexão, statement e result set com try-with-resources. Não edite arquivos gerados manualmente.

## Detalhes e limitações

- **Múltiplos construtores:** se uma classe abstrata declarar vários construtores `public`/`protected` com parâmetro `DataSource`, o processador escolhe um correspondente; prefira um único construtor com `DataSource` para evitar ambiguidade.
- **Sem métodos:** Um DAO sem nenhum método `@Query` ou `@Command` declarado diretamente falha no processamento.
- **Configuração de conexão:** O código gerado apenas obtém conexões do `DataSource` fornecido; pool de conexões e configuração do driver pertencem ao consumidor.

## Relacionados

- [`@Query`](query.md)
- [`@Command`](command.md)
- [Fábrica de statement](../features/statement-factory.md)

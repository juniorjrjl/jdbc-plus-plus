# Fábrica de statement

[English](../../en/features/statement-factory.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

O atributo `statementFactory` de [`@Query`](../annotations/query.md) e [`@Command`](../annotations/command.md) permite que um método DAO construa e vincule seu próprio `java.sql.PreparedStatement`. O processador ainda gera a propriedade de conexão, verificação de nulo, execução, mapeamento de resultado, tratamento de exceção e limpeza de recursos do método.

Use quando a estrutura SQL ou a vinculação de parâmetros for dinâmica (por exemplo com [`DynamicQuery`](dynamic-query.md)), ou quando `@InputParam`, `@InputMap` ou `@InputMapRange` não conseguirem expressar a vinculação necessária.

## Contrato de configuração

Defina `statementFactory = "nomeDoMetodo"` em `@Query` ou `@Command` e deixe `value` em branco (seu padrão).

O método fábrica referenciado deve satisfazer todas as condições abaixo, aplicadas por `CustomizationValidator`:

- **Localização:** declarado no tipo DAO ou em um de seus supertipos; métodos herdados/sobrescritos são resolvidos, e múltiplas sobrecargas distintas correspondentes causam erro de processamento "ambiguous statement factory".
- **Nome:** exatamente o valor de `statementFactory`.
- **Parâmetros:** exatamente os mesmos tipos de parâmetro do método DAO anotado, na mesma ordem, seguidos por um parâmetro final `java.sql.Connection`. A fábrica recebe os parâmetros do método anotado sem alteração.
- **Tipo de retorno:** exatamente `java.sql.PreparedStatement`.
- **Modificadores:** somente método de instância concreto. Não pode ser `static`, `private` nem `abstract`. Deve ser `public` ou `protected`, ou package-private quando declarado no mesmo pacote do tipo DAO. Assim, uma interface pode usar método `default` não estático, e uma classe abstrata pode usar método concreto `public`/`protected` (ou package-private no mesmo pacote).
- **Exceções lançadas:** apenas `java.sql.SQLException` (ou subtipos), subtipos de `RuntimeException` ou `Error`. Outras exceções verificadas são rejeitadas no processamento de anotações.
- **SQL exclusivo:** `value` não vazio não pode ser combinado com `statementFactory` não vazio; o processamento falha se ambos estiverem presentes.
- **Conflito de personalização de entrada:** `statementFactory` não pode ser combinado com `@InputMap` ou `@InputMapRange`; o processamento rejeita qualquer uma das combinações.
- **Forma dos parâmetros:** o método DAO anotado ainda segue a forma normal de parâmetros de entrada (muitos parâmetros simples ou exatamente um parâmetro classe/DTO/record). Como nenhum SQL é interpretado a partir de `value`, a validação SQL-para-parâmetros-do-método é pulada, e anotações `@InputParam` não são aplicadas pelo código de vinculação gerado.

## Comportamento de execução gerado

O método gerado:

1. Abre uma `Connection` do `DataSource` do DAO.
2. Chama `factoryName(parametroMetodo1, parametroMetodo2, ..., connection)` e atribui o statement retornado.
3. Verifica se é `null` e lança `NullPointerException` com a mensagem exata:

   ```text
   Statement factory <nomeDoMetodoFabrica> returned null
   ```

4. Para leitura, chama `statement.executeQuery()` e mapeia o resultado normalmente.
5. Para escrita, chama `statement.executeUpdate()` e retorna linhas afetadas ou chaves geradas conforme configurado.
6. Fecha conexão e statement (e result set quando aplicável) com try-with-resources.
7. Captura `SQLException` e a relança ou envolve na exceção runtime configurada em `packException`.

A fábrica não deve fechar a conexão fornecida nem o statement retornado; a implementação gerada é dona dos dois ciclos de vida. Ela deve preparar o statement, vincular todos os parâmetros e retorná-lo pronto para execução. Para retornos de chave gerada em `@Command`, a fábrica também deve preparar o statement com as opções de chave gerada (por exemplo `connection.prepareStatement(sql, new String[]{"id"})`); `returnedDataNameOrIndex` não configura um statement produzido pela fábrica.

A exceção verificada declarada pela própria fábrica deve ser `SQLException`; se o método gerado usar `packException`, o código gerado captura `SQLException` ao redor da chamada da fábrica como parte do corpo do método e a envolve. Exceções unchecked da fábrica propagam normalmente.

## Exemplos

### Consulta com fábrica simples

Do sample `SelectCategoryGenerationDAO`:

```java
@DAO
public interface SelectCategoryGenerationDAO {
    @Query(statementFactory = "buildFindRecordByName")
    CategorySelectRecordDTO findRecordByNameWithFactory(final String name)
            throws SQLException;

    default PreparedStatement buildFindRecordByName(final String name,
                                                    final Connection connection)
            throws SQLException {
        final var built = DynamicQuery.create("""
                SELECT id, name, priority, created_at, updated_at
                  FROM categories
                 WHERE name = :name:
                """, stmt -> stmt.setString(1, name)).build();
        return built.bind(connection.prepareStatement(built.sql()));
    }
}
```

O código gerado verifica que `buildFindRecordByName(...)` não é nulo antes de executar.

### SQL dinâmico com fragmentos condicionais

```java
@Query(statementFactory = "buildFindRecordByNameAndPriority")
CategorySelectRecordDTO findRecordByNameAndOptionalPriority(final String name,
                                                            final long priority,
                                                            final boolean filterPriority)
        throws SQLException;

default PreparedStatement buildFindRecordByNameAndPriority(final String name,
                                                           final long priority,
                                                           final boolean filterPriority,
                                                           final Connection connection)
        throws SQLException {
    final var built = DynamicQuery.create("""
            SELECT id, name, priority, created_at, updated_at
              FROM categories
             WHERE name = :name:
            """, stmt -> stmt.setString(1, name))
            .when(
                    filterPriority,
                    " AND priority = :priority:",
                    stmt -> stmt.setLong(2, priority)
            )
            .build();
    return built.bind(connection.prepareStatement(built.sql()));
}
```

### Parâmetro multi-valor e binder

```java
@Query(statementFactory = "buildFindRecordsByIds")
List<CategorySelectRecordDTO> findRecordsByIdsWithFactory(final List<Long> ids)
        throws SQLException;

default PreparedStatement buildFindRecordsByIds(final List<Long> ids,
                                                final Connection connection)
        throws SQLException {
    final var built = DynamicQuery.create("""
            SELECT id, name, priority, created_at, updated_at
              FROM categories
            """)
            .append(
                    " WHERE id IN :ids++: ORDER BY id",
                    ids.size(),
                    stmt -> {
                        for (var index = 0; index < ids.size(); index++) {
                            stmt.setLong(index + 1, ids.get(index));
                        }
                    }
            )
            .build();
    return built.bind(connection.prepareStatement(built.sql()));
}
```

### Comando de escrita e chaves geradas

Do `InsertCategoryDAO`:

```java
@Command(statementFactory = "buildInsertWithFactoryReturningId",
         returnedDataNameOrIndex = "id")
long insertWithFactoryReturningId(final String name, final long priority)
        throws SQLException;

default PreparedStatement buildInsertWithFactoryReturningId(final String name,
                                                            final long priority,
                                                            final Connection connection)
        throws SQLException {
    final var built = DynamicQuery.create("""
            INSERT INTO categories (name, priority)
            VALUES (:name:, :priority:)
            """, stmt -> {
        stmt.setString(1, name);
        stmt.setLong(2, priority);
    }).build();
    return built.bind(connection.prepareStatement(built.sql(), new String[]{"id"}));
}
```

A fábrica prepara com `new String[]{"id"}` por conta própria porque a implementação gerada não chamou `prepareStatement`.

### Exceção encapsulada com fábrica

```java
@Command(statementFactory = "buildInsertWithFactoryPackedException",
         packException = CustomSQLException.class)
void insertWithFactoryPackedException(final String name);

default PreparedStatement buildInsertWithFactoryPackedException(
        final String name, final Connection connection) throws SQLException {
    final var built = DynamicQuery.create("""
            INSERT INTO categories_missing_table (name)
            VALUES (:name:)
            """, stmt -> stmt.setString(1, name)).build();
    return built.bind(connection.prepareStatement(built.sql()));
}
```

### Fábrica combinada com mapeamento de coluna completa

```java
@Query(statementFactory = "buildFindOptionalClassByName")
@FullColumnMap("mapCategory")
Optional<CategorySelectClassDTO> findOptionalClassByNameWithFactory(final String name)
        throws SQLException;
```

A fábrica controla SQL/vinculação, enquanto `@FullColumnMap` controla o mapeamento de resultado.

## Regras e limitações

- A fábrica é invocada apenas por métodos gerados; não é um interceptador geral. Recebe os parâmetros brutos do método em ordem mais `Connection`; nenhuma expansão automática de propriedades DTO ocorre.
- `@InputParam`, `@InputMap` e `@InputMapRange` não personalizam a vinculação quando `statementFactory` está presente (`@InputMap` e `@InputMapRange` são explicitamente rejeitados).
- `@ResultBuildStrategy`, o mapeamento de leitura `@PropStrategy`, `@ColumnMapRange`, `@FullColumnMap` e `@ResultSetMap` afetam o mapeamento de resultado/chave como de costume; não alteram a chamada da fábrica.
- Se a fábrica retornar um statement cujo SQL já tem parâmetros vinculados, o código gerado chama apenas `executeQuery()`/`executeUpdate()` nele; não prepara nem vincula novamente.
- A mensagem da verificação de nulidade é exata como mostrada; `NullPointerException` não é envolvida por `packException` (o catch gerado trata `SQLException`).

## Relacionados

- [`@Query`](../annotations/query.md)
- [`@Command`](../annotations/command.md)
- [`@InputMap`](../annotations/input-map.md)
- [`@FullColumnMap`](../annotations/full-column-map.md)
- [Consulta dinâmica](dynamic-query.md)
- [Resolvedor de parâmetros nomeados](named-parameter-resolver.md)

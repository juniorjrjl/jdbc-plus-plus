# `@FullColumnMap`

[English](../../en/annotations/full-column-map.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.method.customize.FullColumnMap` delega o mapeamento completo de uma linha de resultado ou de chave gerada para um método DAO personalizado. Ignora o mapeamento interno de resultado e está disponível em métodos `@Query` e `@Command`.

- `@Retention(SOURCE)`
- `@Target(METHOD)`

## Atributos

| Atributo | Tipo     | Padrão      | Efeito                                                                                                                                |
|----------|----------|-------------|---------------------------------------------------------------------------------------------------------------------------------------|
| `value`  | `String` | obrigatório | Nome de um método mapeador DAO que recebe um `java.sql.ResultSet` e retorna o valor mapeado. Nome vazio é rejeitado no processamento. |

## Regras aplicadas pelo processador

Quando `@FullColumnMap` está presente, o processador valida o método mapeador assim:

- **Resolução:** procura um método com o nome de `value` no tipo DAO ou em seus supertipos com exatamente um parâmetro cujo tipo é exatamente `java.sql.ResultSet`. Métodos ausentes ou ambíguos falham no processamento.
- **Modificadores:** o método deve ser de instância concreto (não `static`, não `private`, não `abstract`). Deve ser `public` ou `protected`, ou package-private quando declarado no mesmo pacote do tipo DAO.
- **Exceções lançadas:** apenas `java.sql.SQLException` (ou subtipos), subtipos de `RuntimeException` ou `Error` são permitidos. Outras exceções verificadas falham no processamento.
- **Tipo de retorno:** deve ser atribuível (com boxing/unboxing de primitivos) ao tipo de resultado esperado:
  - para resultado único `@Query`, o tipo de retorno declarado do método DAO;
  - para `Optional<T>` ou coleção de `T`, o tipo do elemento `T`;
  - para `@Command`, o tipo de retorno declarado do método DAO.
- **Conflitos:** `@FullColumnMap` não pode ser combinada com [`@ColumnMapRange`](column-map-range.md) ou [`@ResultSetMap`](result-set-map.md); o processamento rejeita a combinação.

## Comportamento de mapeamento de leitura (`@Query`)

- A implementação gerada chama o mapeador uma vez por linha, com o cursor do result set na linha atual: `mapper(rs)`.
- Para resultado único, chama `rs.next()` primeiro; se existir linha retorna o resultado do mapeador, senão retorna `null`.
- Para `Optional<T>`, retorna `Optional.of(mapper(rs))` quando existe linha, senão `Optional.empty()`.
- Para coleção, faz loop enquanto `rs.next()` e adiciona cada resultado do mapeador à coleção.
- O método gerado é dono do result set e o fecha com try-with-resources. O mapeador deve ler as colunas necessárias da linha atual, construir o resultado e **não deve** chamar `next()` nem fechar o result set.
- `@FullColumnMap` ignora `@ResultBuildStrategy` e o mapeamento interno `@PropStrategy` para o método anotado; `@ColumnMapRange` é rejeitada, não aplicada.

## Comportamento de mapeamento de escrita (`@Command`)

Para um método `@Command` com `@FullColumnMap`:

- `returnRowsAffected = true` é rejeitado no processamento.
- Tipo de retorno `void` é rejeitado no processamento.
- O código gerado executa `stmt.executeUpdate()`, abre `try (var generatedKeys = stmt.getGeneratedKeys())`, verifica `generatedKeys.next()` e, se existir linha, retorna `mapper(generatedKeys)`.
- Se não existir linha de chave gerada, lança `IllegalStateException("Generated keys not found")`.
- O mapeador deve ler da linha atual de chave gerada e não deve fechar/avançar o result set.
- O statement deve ser preparado com opções de chaves geradas para o driver retornar chaves. Para INSERT, `@Command.returnedDataNameOrIndex` configura isso ao usar SQL em `value`. Ao usar `statementFactory`, a fábrica deve preparar o statement com opções de chave. Geradores de UPDATE/DELETE não solicitam colunas de chave gerada.
- `@InputMap`/`@InputMapRange` e `statementFactory` são personalizações independentes do lado de entrada; `@FullColumnMap` afeta apenas o mapeamento de saída.

## Exemplos

### Leituras única, Optional e coleção

Do sample `SelectCategoryGenerationDAO`:

```java
@DAO
public interface SelectCategoryGenerationDAO {
    @Query(value = """
            SELECT id, name, priority, created_at, updated_at
              FROM categories
             WHERE name = :name:
            """)
    @FullColumnMap("mapCategory")
    CategorySelectClassDTO findClassByNameWithFullColumnMap(final String name)
            throws SQLException;

    @Query(value = """
            SELECT id, name, priority, created_at, updated_at
              FROM categories
             WHERE name = :name:
            """)
    @FullColumnMap("mapCategory")
    Optional<CategorySelectClassDTO> findOptionalClassByNameWithFullColumnMap(
            final String name) throws SQLException;

    @Query(value = """
            SELECT id, name, priority, created_at, updated_at
              FROM categories
             ORDER BY id
            """)
    @FullColumnMap("mapCategory")
    List<CategorySelectClassDTO> findAllClassesWithFullColumnMap()
            throws SQLException;

    default CategorySelectClassDTO mapCategory(final ResultSet rs)
            throws SQLException {
        final var category = new CategorySelectClassDTO();
        category.setId(rs.getLong("id"));
        category.setName(rs.getString("name"));
        category.setPriority(rs.getLong("priority"));
        category.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        category.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return category;
    }
}
```

O mesmo mapeador funciona para resultado único, `Optional` e coleção porque o processador valida o retorno do mapeador contra o tipo do elemento em resultados `Optional`/coleção.

### Escrita com chave gerada

Do sample `InsertCategoryDAO`:

```java
@DAO
public interface InsertCategoryDAO {
    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """, returnedDataNameOrIndex = "id")
    @FullColumnMap("mapGeneratedId")
    long insertFixDataReturnIdWithFullColumnMap(final String name,
                                                final OffsetDateTime createdAt,
                                                final OffsetDateTime updatedAt)
            throws SQLException;

    default long mapGeneratedId(final ResultSet rs) throws SQLException {
        return rs.getLong(1);
    }
}
```

O código gerado chama `mapGeneratedId(generatedKeys)` depois de `generatedKeys.next()`.

### Com fábrica de statement

`@FullColumnMap` compõe com fábrica de statement porque a fábrica cuida da entrada/SQL enquanto o mapeador cuida do mapeamento de resultado:

```java
@Query(statementFactory = "buildFindOptionalClassByName")
@FullColumnMap("mapCategory")
Optional<CategorySelectClassDTO> findOptionalClassByNameWithFactory(
        final String name) throws SQLException;
```

## Detalhes e limitações

- Se o mapeador retornar `void`, o processamento falha apenas no validador de leitura (retorno `void` em `@Query`) ou no validador de escrita (`void` em escrita com `@FullColumnMap`); sempre retorne o valor mapeado.
- O mapeador é invocado uma vez por linha incluída; não deve avançar o cursor nem fazer seu próprio loop.
- Em escritas com chave gerada, ausência de linha de chave gerada causa `IllegalStateException("Generated keys not found")`; o processador não sintetiza chaves.
- `@FullColumnMap` ignora completamente o mapeamento interno de resultado; não espere que `@PropStrategy`, `@ResultBuildStrategy` ou `typeCustomize` influenciem o resultado do método anotado.
- A verificação de compatibilidade de retorno do mapeador aplica boxing para tipos primitivos/boxed; o código gerado ainda exige que o tipo de retorno real do mapeador compile com a chamada/atribuição gerada.

## Relacionados

- [`@Query`](query.md)
- [`@Command`](command.md)
- [`@ResultBuildStrategy`](result-build-strategy.md)
- [`@PropStrategy`](prop-strategy.md)
- [`@ColumnMapRange`](column-map-range.md)
- [`@ResultSetMap`](result-set-map.md)
- [Fábrica de statement](../features/statement-factory.md)

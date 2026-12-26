# Consulta dinâmica

[English](../../en/features/dynamic-query.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.dynamic.DynamicQuery` compõe fragmentos SQL com callbacks opcionais de vinculação de parâmetros pertencentes ao consumidor e resolve parâmetros nomeados JDBC++ quando `build()` é chamado. Faz parte da API pública e também é muito usada dentro de métodos [`statementFactory`](statement-factory.md) no sample.

- `public final class DynamicQuery`
- Nunca cria conexões nem `PreparedStatement`s. O consumidor é dono dos recursos JDBC e deve preparar o statement a partir do SQL construído antes de vincular.

## Tipos principais

### `DynamicQuery.StatementBinder`

```java
@FunctionalInterface
public interface StatementBinder {
    void bind(PreparedStatement statement) throws SQLException;
}
```

Callback pertencente ao consumidor que vincula parâmetros no prepared statement fornecido. Binders são invocados na ordem de registro dos fragmentos e não devem fechar o statement.

### `DynamicQuery.BuiltQuery`

Snapshot imutável retornado por `build()`:

| Método                                                                    | Comportamento                                                                                                                                                                                             |
|---------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `String sql()`                                                            | Retorna o SQL resolvido com placeholders JDBC `?`.                                                                                                                                                        |
| `PreparedStatement bind(PreparedStatement statement) throws SQLException` | Rejeita `null` com `NullPointerException` (`"statement"`), invoca todos os binders dos fragmentos incluídos em ordem no mesmo statement e retorna o mesmo statement. Não fecha nem substitui o statement. |

O snapshot copia o SQL resolvido e a lista de binders incluídos. Alterações posteriores em `DynamicQuery` ou reavaliação de condições `BooleanSupplier` não alteram um `BuiltQuery` existente. Chamar `bind` mais de uma vez reenvoca todos os binders em cada statement fornecido.

## Criação e construção de consultas

### Métodos fábrica

| Método | Comportamento |
| --- | --- |
| `static DynamicQuery create(String mainSql)` | Inicia com um fragmento SQL principal incondicional. `mainSql` nulo lança `NullPointerException` (`"mainSql"`). Nenhum binder é anexado. |
| `static DynamicQuery create(String mainSql, StatementBinder binder)` | O mesmo, com binder principal obrigatório não nulo. Binder nulo lança `NullPointerException` (`"binder"`). |

O fragmento de `create` **não tem tamanho multi-valor** configurado. Como `build()` resolve o fragmento principal com o resolvedor sem tamanho, um marcador `:name++:` no SQL principal lança `IllegalArgumentException("No size provided for multi-value parameter: name")` em tempo de build. Coloque SQL `:name++:` em fragmento adicionado/condicional com tamanho, ou use no SQL principal apenas marcadores `:name:` de valor único.

### Métodos de registro de fragmentos

Todos os métodos de registro alteram e retornam a mesma instância `DynamicQuery`. Fragmentos são concatenados na ordem de registro sem separadores inseridos automaticamente; inclua espaços/quebras de linha nas strings SQL.

| Grupo de métodos                                                                                                                                                                                                                                                          | Comportamento                                                                                                                                                                                        |
|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `append(String sql)`                                                                                                                                                                                                                                                      | Adiciona fragmento SQL incondicional sem binder e sem tamanho multi-valor. SQL `null` lança `NullPointerException` (`"sql"`).                                                                        |
| `append(String sql, @Nullable StatementBinder binder)`                                                                                                                                                                                                                    | Fragmento incondicional com binder opcional; binder `null` significa nenhum callback de vinculação.                                                                                                  |
| `append(String sql, int multiValueSize)`                                                                                                                                                                                                                                  | Fragmento incondicional com tamanho usado para todo marcador `:name++:` no fragmento. Tamanho negativo lança `IllegalArgumentException("Multi-value size must be non-negative: ...")` imediatamente. |
| `append(String sql, int multiValueSize, @Nullable StatementBinder binder)`                                                                                                                                                                                                | O mesmo com binder opcional.                                                                                                                                                                         |
| `when(boolean condition, String sql)` / `when(boolean condition, String sql, @Nullable StatementBinder binder)` / `when(boolean condition, String sql, int multiValueSize)` / `when(boolean condition, String sql, int multiValueSize, @Nullable StatementBinder binder)` | Registra fragmento incluído somente quando `condition` for `true` em tempo de `build()`.                                                                                                             |
| `when(BooleanSupplier condition, ...)` com as mesmas formas `(sql)`, `(sql, binder)`, `(sql, multiValueSize)`, `(sql, multiValueSize, binder)`                                                                                                                            | A condição é avaliada em cada chamada `build()`. Condição `null` lança `NullPointerException` (`"condition"`); tamanho negativo lança `IllegalArgumentException` no registro.                        |
| `whenNot(boolean condition, ...)` e `whenNot(BooleanSupplier condition, ...)` com as mesmas quatro formas `(sql)`, `(sql, binder)`, `(sql, multiValueSize)`, `(sql, multiValueSize, binder)`                                                                              | Inclui o fragmento quando `condition` for `false` em tempo de build. `BooleanSupplier` `null` lança `NullPointerException` (`"condition"`).                                                          |

Todas as sobrecargas rejeitam SQL `null` e tamanhos multi-valor negativos. Condições e binders são armazenados até build/bind; condições executam durante `build()`.

### `build()`

```java
BuiltQuery built = dynamicQuery.build();
```

- Itera fragmentos registrados em ordem e avalia a condição de cada fragmento.
- Para fragmentos incluídos, resolve parâmetros nomeados com `NamedParameterResolver`:
  - se o fragmento tem `multiValueSize`, todo `:name++:` no fragmento expande usando esse tamanho;
  - caso contrário, chama o resolvedor sem tamanho, que rejeita `:name++:`.
- Concatena o SQL resolvido exatamente e coleta binders não nulos na ordem de inclusão.
- `:name:` vira `?`.
- `:name++:` vira lista entre parênteses separada por vírgula e espaço, por exemplo `(?, ?, ?)`. Tamanho `0` é aceito (não negativo) e produz `()`.
- Retorna um snapshot `BuiltQuery`.

## Exemplos

### SQL principal com binder

Do sample `SelectCategoryGenerationDAO`:

```java
final var built = DynamicQuery.create("""
        SELECT id, name, priority, created_at, updated_at
          FROM categories
         WHERE name = :name:
        """, stmt -> stmt.setString(1, name)).build();
try (var stmt = connection.prepareStatement(built.sql())) {
    built.bind(stmt);
    // execute stmt
}
```

### Fragmento condicional

```java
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
```

Esta é a fábrica `buildFindRecordByNameAndPriority` do sample. O fragmento condicional carrega seu próprio espaço inicial e seu próprio binder; se a condição for falsa, fragmento e binder são omitidos.

### Fragmento multi-valor com vinculação por elemento

Da fábrica `buildFindRecordsByIds` do sample:

```java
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
```

O `multiValueSize` (`ids.size()`) resolve `:ids++:` para essa quantidade de placeholders; o binder vincula manualmente cada elemento começando no índice JDBC `1`.

### Reutilizando um snapshot construído

```java
var built = DynamicQuery.create("SELECT id, name FROM categories WHERE id = :id:",
                stmt -> stmt.setLong(1, 10L))
        .build();

try (var first = connection.prepareStatement(built.sql());
     var second = connection.prepareStatement(built.sql())) {
    built.bind(first);
    built.bind(second); // invoca o mesmo binder novamente em um novo statement
}
```

## Detalhes e limitações

- Esta classe apenas compõe strings SQL e callbacks de vinculação. Não abre conexões, prepara statements, executa consultas, fecha statements ou gerencia transações.
- Como o JDBC fixa o SQL no preparo, sempre chame `connection.prepareStatement(built.sql())` primeiro e depois `built.bind(statement)`. Não prepare com SQL diferente supondo que os binders se alinhem.
- Índices de parâmetros dos binders são totalmente gerenciados pelo consumidor. Se fragmentos condicionais mudarem a forma do SQL, mantenha índices dos binders e SQL em sincronia; `DynamicQuery` não valida contagem de placeholders JDBC contra binders.
- Métodos de registro de `DynamicQuery` são fluentes e mutáveis; `build()` cria snapshot dos fragmentos incluídos e binders. Condições podem ser avaliadas mais de uma vez ao longo de vários `build()`, então evite efeitos colaterais em `BooleanSupplier`s se reconstruir.
- `build()` propaga `RuntimeException`s das condições e `IllegalArgumentException` de marcadores `:name++:` não resolvidos.
- `bind` propaga `SQLException` do primeiro binder que falhar; não a envolve.
- A classe não documenta thread safety; não altere um `DynamicQuery` concorrentemente sem sincronização externa.
- A interpretação de parâmetros nomeados segue as convenções descritas em [Resolvedor de parâmetros nomeados](named-parameter-resolver.md). Nomes são reconhecidos com `[A-Za-z0-9_]+` e marcadores devem terminar com `:` ou `++:`.

## Relacionados

- [Resolvedor de parâmetros nomeados](named-parameter-resolver.md)
- [Fábrica de statement](statement-factory.md)
- [`@Query`](../annotations/query.md)
- [`@Command`](../annotations/command.md)

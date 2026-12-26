# `@InputMap` e `@InputMapRange`

[English](../../en/annotations/input-map.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.method.customize.InputMap` e `InputMapRange` delegam a vinculação de parâmetros de `PreparedStatement` em métodos `@Query` e `@Command` para métodos DAO personalizados. Eles substituem toda ou parte da vinculação gerada, enquanto o processador ainda prepara o statement, executa e fecha todos os recursos JDBC.

- `@InputMap`: `@Retention(SOURCE)`, `@Target(METHOD)`
- `@InputMapRange`: `@Retention(SOURCE)`, `@Target(METHOD)`, `@Repeatable(InputMapRanges.class)`
- `@InputMapRanges`: anotação contêiner para `@InputMapRange` repetida; use anotações `@InputMapRange` repetidas em vez de declarar o contêiner diretamente.

## Atributos

### `@InputMap`

| Atributo | Tipo     | Padrão      | Efeito                                                           |
|----------|----------|-------------|------------------------------------------------------------------|
| `value`  | `String` | obrigatório | Nome do método DAO que vincula todos os parâmetros do statement. |

Formato da chamada gerada:

```java
inputMapMethod(stmt, methodParam1, methodParam2, /* ... */);
```

O valor de retorno é ignorado. Todos os parâmetros do método DAO anotado são passados como estão, na ordem de declaração (incluindo um parâmetro DTO/record/coleção como objeto único, não suas propriedades individuais).

### `@InputMapRange`

| Atributo | Tipo     | Padrão      | Efeito                                                                                |
|----------|----------|-------------|---------------------------------------------------------------------------------------|
| `value`  | `String` | obrigatório | Nome do método DAO chamado no início do intervalo.                                    |
| `start`  | `int`    | obrigatório | Primeira posição inclusiva do parâmetro do statement interpretado, baseada em 1.      |
| `end`    | `int`    | obrigatório | Última posição inclusiva do parâmetro do statement interpretado; deve ser `>= start`. |

Formato da chamada gerada em um intervalo que começa na posição `P`:

```java
rangeMethod(stmt, methodParam1, methodParam2, /* ... */, P);
```

O argumento `int` final é a posição baseada em 1 (`P`) do início do intervalo na lista de parâmetros interpretada do statement. O valor de retorno é ignorado. Parâmetros fora dos intervalos configurados continuam sendo vinculados pela vinculação gerada normal.

### `@InputMapRanges`

| Atributo | Tipo              | Padrão      | Efeito                                                                                 |
|----------|-------------------|-------------|----------------------------------------------------------------------------------------|
| `value`  | `InputMapRange[]` | obrigatório | Contêiner de anotação repetível; use apenas implicitamente repetindo `@InputMapRange`. |

## Validação e comportamento de execução

- Os intervalos são ordenados por `start` antes do planejamento.
- Para cada intervalo, o processamento exige `start >= 1`, `end >= start`, nenhuma sobreposição com intervalo anterior (`start > previousEnd`) e `end <=` quantidade de parâmetros interpretados do statement. Violações lançam `IllegalArgumentException` durante o processamento de anotações.
- Para um intervalo, a vinculação gerada pula a vinculação normal das posições cobertas e invoca o mapeador uma vez no início do intervalo; a posição de vinculação avança por `end - start + 1`.
- Posições de intervalo referem-se à lista de parâmetros nomeados interpretada pelo processador (uma posição por marcador `:name:` ou `:name++:`). Em statements em que cada marcador expande para um placeholder JDBC, essa também é a posição do placeholder JDBC baseada em 1.
- `@InputMap` conflita com `statementFactory` não vazio: o processamento falha com erro se ambos forem usados. `@InputMapRange` também conflita com `statementFactory`.
- Se `@InputMap` e `@InputMapRange` estiverem ambos presentes, o gerador verifica `@InputMap` primeiro, emite a chamada de vinculação personalizada completa e ignora os intervalos. Evite combiná-los.
- Diferentemente de `@FullColumnMap` e `statementFactory`, as assinaturas dos mapeadores `@InputMap` e `@InputMapRange` **não são validadas pelo validador do processador**. O código gerado chama o método diretamente, então método ausente ou assinatura errada falha na compilação do código gerado.
- Declare o método personalizado como método de instância concreto acessível pela implementação gerada (um método `default` em interface ou um método concreto `public`/`protected`/mesmo pacote em classe abstrata). Ele deve declarar `throws SQLException` conforme necessário; recebe o `PreparedStatement` gerado e deve vinculá-lo, não fechá-lo.
- `@InputMap`/`@InputMapRange` personalizam apenas a vinculação de entrada. O mapeamento de resultado de leitura (`@ResultBuildStrategy`, `@PropStrategy`, `@FullColumnMap`, `@ColumnMapRange`) e chaves/retornos de escrita continuam valendo.
- Com `statementFactory`, a vinculação pertence à fábrica; `@InputMap` e `@InputMapRange` são rejeitados.
- Quando os parâmetros incluem marcadores multi-valor `:name++:`, o mapeamento normal de entrada faz a expansão e iteração. Um intervalo personalizado trata cada marcador como uma posição de intervalo; se um intervalo cobrir um marcador, o método personalizado é responsável por vincular todos os seus valores. O argumento `int` final de posição ainda é a posição interpretada do marcador, não necessariamente o índice JDBC expandido quando existem marcadores multi-valor anteriores.

## Exemplos

### Vinculação completa com `@InputMap`

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
@InputMap("bindInsert")
void insertWithBoundInput(String name, long priority) throws SQLException;

default void bindInsert(PreparedStatement stmt, String name, long priority)
        throws SQLException {
    stmt.setString(1, name);
    stmt.setLong(2, priority);
}
```

### Vinculação por intervalo para parâmetro DTO

Do sample `SelectUserDAO` / `InsertUserDAO`, um UUID é armazenado como bytes. O intervalo cobre a posição interpretada `1` e recebe o DTO inteiro como argumento do parâmetro do método:

```java
@DAO
public interface InsertUserDAO {
    @Command(value = """
            INSERT INTO users (user_identifier, first_name, last_name, email, birth_date)
            VALUES (:user_identifier:, :firstName:, :lastName:, :email:, :birthDate:)
            """, returnedDataNameOrIndex = "id")
    @ResultSetMap("toUUID")
    @InputMapRange(value = "toBytes", start = 1, end = 1)
    UUID insertReturnUUIDPKMySQLAndOracle(final UserInsertPKUUIDDTO dto)
            throws SQLException;

    default byte[] toBytes(final PreparedStatement stmt,
                           final UserInsertPKUUIDDTO dto,
                           final int paramIndex) throws SQLException {
        final var bb = ByteBuffer.wrap(new byte[16]);
        bb.putLong(dto.userIdentifier().getMostSignificantBits());
        bb.putLong(dto.userIdentifier().getLeastSignificantBits());
        stmt.setBytes(paramIndex, bb.array());
        return bb.array();
    }
}
```

O código gerado chama `toBytes(stmt, dto, 1)`, ignora o `byte[]` retornado e então vincula os demais parâmetros do statement normalmente.

### Vinculação por intervalo em consulta de leitura

```java
@DAO
public interface SelectUserDAO {
    @Query(value = """
            SELECT id, user_identifier, first_name, last_name, email,
                   birth_date, created_at, updated_at
              FROM users
             WHERE id = :id:
            """)
    @ResultBuildStrategy(CONSTRUCTOR)
    @InputMapRange(value = "toBytes", start = 1, end = 1)
    @ColumnMapRange(value = "toUUID", start = 1, end = 1)
    @ColumnMapRange(value = "toUUID", start = 2, end = 2)
    Optional<UserClassConstructor> selectOptionalByMappedId(final UUID id)
            throws SQLException;

    default byte[] toBytes(final PreparedStatement stmt,
                           final UUID id,
                           final int paramIndex) throws SQLException {
        final var bb = ByteBuffer.wrap(new byte[16]);
        bb.putLong(id.getMostSignificantBits());
        bb.putLong(id.getLeastSignificantBits());
        stmt.setBytes(paramIndex, bb.array());
        return bb.array();
    }
}
```

### Múltiplos intervalos

Repita `@InputMapRange` para segmentos separados da lista de parâmetros do statement. Os intervalos são ordenados por `start`; não podem se sobrepor e devem permanecer dentro da quantidade de parâmetros interpretados do statement.

## Regras e limitações

- Métodos personalizados recebem todos os parâmetros do método em cada chamada, seguidos pela posição inicial do intervalo no caso de `@InputMapRange`. Eles não recebem o índice atual de cada parâmetro individual dentro de um intervalo.
- O valor de retorno de ambas as formas de mapeador é ignorado.
- A chamada gerada ao mapeador não valida nem envolve exceções personalizadas de vinculação além do tratamento de `SQLException` do método ao redor; falhas de vinculação lançam `SQLException` e seguem a configuração `packException` do método.
- Não feche o `PreparedStatement` fornecido; o código gerado é dono do seu ciclo de vida.
- `@InputMap`/`@InputMapRange` não alteram o texto SQL nem a resolução de parâmetros nomeados; substituem apenas chamadas de vinculação de parâmetros.
- Para SQL e vinculação personalizados juntos, use [`statementFactory`](../features/statement-factory.md).

## Relacionados

- [`@Query`](query.md)
- [`@Command`](command.md)
- [`@InputParam`](input-param.md)
- [Fábrica de statement](../features/statement-factory.md)
- [Consulta dinâmica](../features/dynamic-query.md)

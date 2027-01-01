# `@ColumnMapRange`

[English](../../en/annotations/column-map-range.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.method.customize.ColumnMapRange` substitui uma faixa contígua de posições de estratégia de mapeamento de resultado de leitura por um método mapeador DAO personalizado. Aplica-se a métodos `@Query` com mapeamento por construtor, fábrica estática ou setter.

- `@Retention(SOURCE)`
- `@Target(METHOD)`
- `@Repeatable(ColumnMapRanges.class)`
- `@ColumnMapRanges` é o contêiner de anotação repetível: use anotações `@ColumnMapRange` repetidas em vez de declarar o contêiner diretamente.

## Atributos

| Atributo | Tipo     | Padrão      | Efeito                                                                   |
|----------|----------|-------------|--------------------------------------------------------------------------|
| `value`  | `String` | obrigatório | Nome do método mapeador DAO personalizado.                               |
| `start`  | `int`    | obrigatório | Primeira posição inclusiva da estratégia, baseada em 1. Deve ser `>= 1`. |
| `end`    | `int`    | obrigatório | Última posição inclusiva da estratégia; deve ser `>= start`.             |

`@ColumnMapRanges` possui um atributo:

| Atributo | Tipo               | Padrão      | Efeito                                                                |
|----------|--------------------|-------------|-----------------------------------------------------------------------|
| `value`  | `ColumnMapRange[]` | obrigatório | Contêiner de anotação repetível; normalmente omitido no código-fonte. |

## Como as posições são contadas

As faixas referem-se a **posições de estratégia de mapeamento**, não diretamente a números brutos de coluna do result set:

- No mapeamento `CONSTRUCTOR`, as estratégias são os parâmetros do construtor na ordem de declaração; posições `1..n` correspondem aos argumentos do construtor.
- No mapeamento `STATIC_FACTORY`, as estratégias são os parâmetros do método de fábrica na ordem de declaração; posições `1..n` correspondem aos argumentos da fábrica.
- No mapeamento `SETTER`, as estratégias são os campos não ignorados na ordem processada; as posições correspondem a essas estratégias de mapeamento.
- No mapeamento `BUILDER`, as estratégias são os campos não estáticos declarados do builder na ordem de declaração, excluindo campos ignorados; as posições correspondem a essas propriedades mapeadas do builder.
- As faixas são ordenadas por `start` antes do planejamento. Cada faixa exige `start >= 1`, `end >= start`, nenhuma sobreposição com faixa anterior (`start > previousEnd`) e `end <=` quantidade de estratégias. Violações lançam `IllegalArgumentException` durante o processamento de anotações.
- Para cada posição coberta por uma faixa (`start` até `end`, inclusive), o código gerado chama o mapeador uma vez com `(ResultSet, position)`, onde `position` é a posição de mapeamento baseada em 1 (`strategyIndex + 1`).
- No mapeamento `CONSTRUCTOR`, o resultado de cada chamada ao mapeador é passado como o argumento do construtor para sua posição de estratégia correspondente. Todo parâmetro do construtor continua recebendo um argumento.
- No mapeamento `STATIC_FACTORY`, o resultado de cada chamada ao mapeador é passado como o argumento do método de fábrica para sua posição de estratégia correspondente.
- Nos mapeamentos `SETTER` e `BUILDER`, o resultado de cada chamada ao mapeador é guardado em uma variável local `rs...` e passado ao setter correspondente (ou setter do builder) na cadeia gerada.
- O mapeador recebe o índice da posição de mapeamento, não um nome explícito de coluna nem o `resultSetIndex` personalizado de uma estratégia. No caso comum em que as estratégias seguem a ordem das colunas selecionadas, posição e índice JDBC de coluna coincidem. Em geral o mapeador lê a linha atual com `rs.get*(columnIndex)`.
- O mapeamento de resultado não usa nem modifica a variável `paramIndex` de vinculação do statement, então `@ColumnMapRange` funciona tanto em consultas com parâmetros quanto sem parâmetros.
- `@ColumnMapRange` é ignorada na geração de resultado simples e em `@FullColumnMap` (a anotação não pode ser combinada com `@FullColumnMap`; o processamento rejeita a combinação).
- Assinaturas do mapeador **não são validadas pelo processador**; a compilação do código gerado impõe compatibilidade de parâmetros/retorno com a chamada gerada. Use um método de instância concreto no DAO ou em um supertipo (por exemplo, um método `default` em interface).
- O mapeador deve ler da linha atual do result set fornecida e não deve chamar `next()` nem fechar o result set; o código gerado é dono da iteração e do ciclo de vida.

## Exemplo

Do sample `SelectUserDAO`, UUIDs são armazenados como bytes. A consulta mapeia duas posições de estratégia de construtor com duas faixas de coluna única:

```java
@DAO
public interface SelectUserDAO {
    @Query(value = """
            SELECT id,
                   user_identifier,
                   first_name,
                   last_name,
                   email,
                   birth_date,
                   created_at,
                   updated_at
              FROM users
             WHERE id = :id:
            """)
    @ResultBuildStrategy(CONSTRUCTOR)
    @InputMapRange(value = "toBytes", start = 1, end = 1)
    @ColumnMapRange(value = "toUUID", start = 1, end = 1)
    @ColumnMapRange(value = "toUUID", start = 2, end = 2)
    Optional<UserClassConstructor> selectOptionalByMappedId(final UUID id)
            throws SQLException;

    default UUID toUUID(final ResultSet rs, final int columnIndex)
            throws SQLException {
        final var bb = ByteBuffer.wrap(rs.getBytes(columnIndex));
        final long mostSigBits = bb.getLong();
        final long leastSigBits = bb.getLong();
        return new UUID(mostSigBits, leastSigBits);
    }
}
```

O código de leitura gerado chama `toUUID(rs, 1)` e `toUUID(rs, 2)` ao mapear as posições correspondentes do construtor.

O `SelectCategoryGenerationDAO` do sample também exercita mapeamento por setter, faixas com múltiplas posições e consulta sem parâmetros:

```java
@Query(value = """
        SELECT id,
               name,
               priority,
               created_at,
               updated_at
          FROM categories
         ORDER BY id
        """)
@ResultBuildStrategy(value = SETTER)
@ColumnMapRange(value = "toLowerCaseName", start = 2, end = 2)
@ColumnMapRange(value = "toOffsetDateTime", start = 4, end = 5)
List<CategorySelectClassDTO> findAllClassesWithColumnMapRange() throws SQLException;

default String toLowerCaseName(final ResultSet rs, final int columnIndex) throws SQLException {
    return rs.getString(columnIndex).toLowerCase(Locale.ROOT);
}

default OffsetDateTime toOffsetDateTime(final ResultSet rs, final int columnIndex)
        throws SQLException {
    return rs.getObject(columnIndex, OffsetDateTime.class);
}
```

Para esse método, o código gerado lê `id` e `priority` normalmente, chama `toLowerCaseName(rs, 2)` e atribui via `setName`, e chama `toOffsetDateTime(rs, 4)` e `toOffsetDateTime(rs, 5)` atribuindo via `setCreatedAt` e `setUpdatedAt`. O sample também mapeia um record com mapeamento por construtor usando as mesmas faixas.

## Detalhes e limitações

- `@ColumnMapRange` afeta apenas o mapeamento de resultado de leitura; não altera SQL nem vinculação de entrada. Para vinculação de entrada UUID no sample, é usado `@InputMapRange`.
- A assinatura do mapeador é `(ResultSet, int)` e seu retorno deve ser compatível com o parâmetro do construtor, parâmetro da fábrica ou tipo do setter em cada posição coberta.
- Cada posição coberta invoca o mapeador uma vez com o índice baseado em 1 dessa posição.
- Múltiplas faixas devem ser não sobrepostas e são ordenadas internamente por `start`; a ordem gerada segue as posições ordenadas.
- O mapeador personalizado ignora o getter padrão do result set para posições cobertas; o mapeamento de tipo de `@PropStrategy` por construtor/fábrica não se aplica dentro da faixa.

## Relacionados

- [`@Query`](query.md)
- [`@ResultBuildStrategy`](result-build-strategy.md)
- [`@PropStrategy`](prop-strategy.md)
- [`@FullColumnMap`](full-column-map.md)
- [`@InputMap`](input-map.md)
- [Conversão de tipos](../features/type-conversion.md)

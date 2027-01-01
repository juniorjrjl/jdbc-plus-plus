# Conversão de tipos

[English](../../en/features/type-conversion.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

O JDBC++ usa tipos Java e `br.com.jdbcpp.api.JDBCITypeConverterEnum` para selecionar setters de `PreparedStatement` e getters de `ResultSet` JDBC padrão no código gerado. Esta página documenta os valores públicos do enum, os mapeamentos internos exatos do processador e como as sobrescritas `typeCustomize` se aplicam.

## `JDBCITypeConverterEnum`

`br.com.jdbcpp.api.JDBCITypeConverterEnum` é um enum público. Cada constante possui uma string de tipo anulável disponível via `String getType()`; `NONE.getType()` retorna `null`.

| Constante do enum | Valor de `getType()`     |
|-------------------|--------------------------|
| `NONE`            | `null`                   |
| `INT`             | `"int"`                  |
| `LONG`            | `"long"`                 |
| `DOUBLE`          | `"double"`               |
| `FLOAT`           | `"float"`                |
| `BOOLEAN`         | `"boolean"`              |
| `SHORT`           | `"short"`                |
| `BYTE`            | `"byte"`                 |
| `STRING`          | `"java.lang.String"`     |
| `BIG_DECIMAL`     | `"java.math.BigDecimal"` |
| `DATE`            | `"java.sql.Date"`        |
| `TIME`            | `"java.sql.Time"`        |
| `TIMESTAMP`       | `"java.sql.Timestamp"`   |
| `BYTES`           | `"byte[]"`               |

## Vinculação de entrada interna (setters de `PreparedStatement`)

A vinculação de entrada gerada escolhe um setter pela string exata do tipo Java da expressão vinculada. A vinculação cobre parâmetros simples de método, propriedades de DTO e resultados de extração de enum.

| Tipo exato             | Setter gerado                 |
|------------------------|-------------------------------|
| `int`                  | `setInt(index, value)`        |
| `long`                 | `setLong(index, value)`       |
| `double`               | `setDouble(index, value)`     |
| `float`                | `setFloat(index, value)`      |
| `boolean`              | `setBoolean(index, value)`    |
| `short`                | `setShort(index, value)`      |
| `byte`                 | `setByte(index, value)`       |
| `java.lang.String`     | `setString(index, value)`     |
| `java.math.BigDecimal` | `setBigDecimal(index, value)` |
| `java.sql.Date`        | `setDate(index, value)`       |
| `java.sql.Time`        | `setTime(index, value)`       |
| `java.sql.Timestamp`   | `setTimestamp(index, value)`  |
| `byte[]`               | `setBytes(index, value)`      |
| Qualquer outro         | `setObject(index, value)`     |

Notadamente, wrappers boxed como `Integer`, `Long`, `Double`, `Boolean` e arrays `byte[]` são distintos dos primitivos quando listados, e todos caem em `setObject` exceto `String`, `BigDecimal`, `sql.Date`, `sql.Time`, `sql.Timestamp` e `byte[]`. Tipos como `UUID`, `OffsetDateTime`, `LocalDate` e primitivos boxed usam `setObject`; o suporte do driver determina a persistência.

### Enums na entrada

Quando um parâmetro de método ou propriedade de DTO é enum, [`@InputParam.enumMethodValue`](../annotations/input-param.md) (padrão `"toString"`) seleciona um método de enum sem argumentos. O tipo de retorno do método, não o tipo do enum, determina o setter da tabela acima. Por exemplo:

- `toString` retorna `String` → `setString`.
- `ordinal` retorna `int` → `setInt`.
- método personalizado retornando `String` → `setString`.

### Sobrescrita `typeCustomize` na entrada

Defina [`@InputParam(typeCustomize = ...)`](../annotations/input-param.md) em um parâmetro simples ou propriedade de DTO para selecionar o setter pela string de tipo do `JDBCITypeConverterEnum` em vez do tipo Java da expressão vinculada. Para enums, um `typeCustomize` explícito tem precedência sobre o tipo de retorno inferido de `enumMethodValue` na seleção do setter, enquanto a expressão vinculada permanece a chamada do método do enum. `NONE` mantém a seleção padrão.

## Mapeamento de saída interno (getters de `ResultSet`)

Leitores gerados escolhem um getter pelo tipo Java declarado do campo de resultado, campo do builder, parâmetro de construtor, parâmetro de fábrica estática, tipo de retorno/elemento de resultado simples ou tipo de retorno de chave gerada. O mesmo mapeamento é usado no mapeamento `@PropStrategy` por construtor/setter/builder/fábrica estática, em resultados escalares/simples de `@Query` (da coluna `1`) e na leitura direta de chave gerada.

Defina [`@PropStrategy(typeCustomize = ...)`](../annotations/prop-strategy.md) em um campo de resultado, campo do builder, parâmetro de construtor ou parâmetro de fábrica estática para selecionar o getter pela string de tipo do `JDBCITypeConverterEnum` em vez do tipo declarado. Aplica-se ao mapeamento setter, builder, por construtor e por fábrica estática; `NONE` mantém a seleção pelo tipo declarado. Se a string de tipo selecionada não for uma das strings exatas da tabela, o getter recai em `getObject(column, DeclaredType.class)`.

| Tipo declarado                 | Getter gerado                   |
|--------------------------------|---------------------------------|
| `int`, `java.lang.Integer`     | `getInt(column)`                |
| `long`, `java.lang.Long`       | `getLong(column)`               |
| `double`, `java.lang.Double`   | `getDouble(column)`             |
| `float`, `java.lang.Float`     | `getFloat(column)`              |
| `boolean`, `java.lang.Boolean` | `getBoolean(column)`            |
| `short`, `java.lang.Short`     | `getShort(column)`              |
| `byte`, `java.lang.Byte`       | `getByte(column)`               |
| `java.lang.String`             | `getString(column)`             |
| `java.math.BigDecimal`         | `getBigDecimal(column)`         |
| `java.sql.Date`                | `getDate(column)`               |
| `java.sql.Time`                | `getTime(column)`               |
| `java.sql.Timestamp`           | `getTimestamp(column)`          |
| `byte[]`                       | `getBytes(column)`              |
| Qualquer outro                 | `getObject(column, Type.class)` |

### Ressalva de nulo em tipos boxed

Wrappers numéricos/booleanos boxed usam os getters primitivos `getInt`/`getLong`/etc. No JDBC padrão, SQL `NULL` retornado de um getter primitivo vira o padrão do primitivo (`0`, `false`) e depois é boxed, então um campo `Integer`/`Long` pode receber `0` em vez de `null`. Use `@FullColumnMap` ou um mapeador personalizado se a distinção de `NULL` importar.

## Onde `typeCustomize` se aplica

| Local                         | Estado                                                                                                                                                                                                                                                                                                                                                                                                                         |
|-------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `@Command.typeCustomize`      | Passado para a leitura de chave gerada em retornos diretos de chave gerada de métodos de escrita. Seleciona o getter pela string de tipo de `JDBCITypeConverterEnum` em vez do tipo de retorno do método. Quando `@FullColumnMap` ou `@ResultSetMap` está presente, o mapeador personalizado trata a chave e `typeCustomize` é ignorado. Apenas INSERT prepara colunas de chave gerada. Não exercitado pelos testes do sample. |
| `@PropStrategy.typeCustomize` | Seleciona o getter `ResultSet` pela string de tipo do enum em vez do tipo declarado do campo de resultado, campo do builder ou parâmetro no mapeamento setter, builder, por construtor e por fábrica estática. O resultado do getter selecionado deve ser atribuível ao parâmetro do setter, do setter do builder, do construtor ou da fábrica. Ignorado por `@FullColumnMap`; segmentos personalizados de `@ColumnMapRange` usam seu mapeador.                                                          |
| `@InputParam.typeCustomize`   | Seleciona o setter `PreparedStatement` pela string de tipo do enum em vez do tipo Java da expressão vinculada para parâmetros simples e propriedades de DTO. Para enums, um `typeCustomize` explícito tem precedência sobre o tipo de retorno de `enumMethodValue`. O setter selecionado deve aceitar o tipo da expressão vinculada. Não é aplicado quando um `statementFactory` fornece a vinculação de entrada.              |

Para conversões de saída não listadas acima, use o fallback interno ou um mapeador personalizado como [`@FullColumnMap`](../annotations/full-column-map.md) / [`@ColumnMapRange`](../annotations/column-map-range.md). Para vinculação de entrada personalizada use [`@InputMap`](../annotations/input-map.md) / [`@InputMapRange`](../annotations/input-map.md).

## Exemplos

Vinculação de entrada por tipo Java:

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertCategory(String name, long priority) throws SQLException;
// setString(1, name); setLong(2, priority);

@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertCategoryBoxed(String name, Long priority) throws SQLException;
// setString(1, name); setObject(2, priority);
```

Conversão de enum na entrada (do sample):

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertInsertEnumToStringAndInt(
        @InputParam(statementField = "priority", enumMethodValue = "ordinal")
        CategoryTypeEnum categoryOrder,
        @InputParam(statementField = "name")
        CategoryTypeEnum categoryName
) throws SQLException;
// ordinal() retorna int -> setInt; toString() padrão retorna String -> setString
```

Sobrescritas `typeCustomize` de entrada e saída (usadas pelo sample):

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertSimpleWithCustomType(
        String name,
        @InputParam(typeCustomize = JDBCITypeConverterEnum.LONG) Long priority) throws SQLException;
// setString para name; setLong para priority em vez de setObject.

public class CategoryCustomTypeClassDTO {
    @PropStrategy(typeCustomize = JDBCITypeConverterEnum.STRING)
    private String id; // getString("id") em vez de getLong("id")
}
```

Getters de saída para tipos internos e fallback:

```java
@PropStrategy
private long id;                 // getLong("id")
@PropStrategy
private OffsetDateTime createdAt; // getObject("created_at", OffsetDateTime.class)
@PropStrategy
private UUID userIdentifier;     // getObject("user_identifier", UUID.class)
```

`typeCustomize` na leitura de chave gerada (não está no sample; verifique contra seu driver):

```java
@Command(value = "INSERT INTO categories (name) VALUES (:name:)",
         returnedDataNameOrIndex = "id",
         typeCustomize = JDBCITypeConverterEnum.STRING)
String insertReturningStringId(String name) throws SQLException;
// Lê a coluna 1 de chave gerada com getString(1) e retorna a String.
```

## Regras e limitações

- Os mapeamentos são baseados em correspondência exata de string de tipo. Um subtipo, wrapper boxed ou tipo `java.time` não listado cai em `setObject`/`getObject(column, Type.class)`.
- `getObject(column, Type.class)` exige suporte do driver ao tipo solicitado; o sample depende disso para valores `UUID`, `OffsetDateTime` e do estilo `LocalDate`.
- `@Command.typeCustomize`, `@PropStrategy.typeCustomize` e `@InputParam.typeCustomize` não validam se o getter/setter selecionado é atribuível ao tipo declarado ou vinculado; uma combinação incompatível falha na compilação do código gerado.
- `typeCustomize` altera apenas o getter ou setter JDBC selecionado; não converte valores entre tipos Java nem altera a resolução de placeholders SQL.
- A vinculação de enum usa o tipo de retorno do método do enum, não a classe enum; garanta que o método selecionado exista e seja acessível.
- A conversão de tipos não altera a resolução de placeholders SQL; veja [Resolvedor de parâmetros nomeados](named-parameter-resolver.md).

## Relacionados

- [`@InputParam`](../annotations/input-param.md)
- [`@PropStrategy`](../annotations/prop-strategy.md)
- [`@Command`](../annotations/command.md)
- [`@Query`](../annotations/query.md)
- [`@FullColumnMap`](../annotations/full-column-map.md)
- [Resolvedor de parâmetros nomeados](named-parameter-resolver.md)

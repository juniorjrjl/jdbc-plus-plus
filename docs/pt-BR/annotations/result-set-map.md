# `@ResultSetMap`

[English](../../en/annotations/result-set-map.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.method.customize.ResultSetMap` delega o mapeamento do `ResultSet` de chave gerada de um método `@Command` para um método DAO personalizado. É usado em métodos de escrita que retornam um valor de chave primária gerada.

- `@Retention(SOURCE)`
- `@Target(METHOD)`

## Atributos

| Atributo | Tipo     | Padrão      | Efeito                                                                                                               |
|----------|----------|-------------|----------------------------------------------------------------------------------------------------------------------|
| `value`  | `String` | obrigatório | Nome do método DAO invocado com o `ResultSet` de chaves geradas e a posição de coluna baseada em 1 (atualmente `1`). |

## Comportamento gerado real

Para um método de escrita que chega ao mapeamento de chaves geradas (retorno não void, `returnRowsAffected = false`), a implementação gerada faz:

```java
stmt.executeUpdate();
try (var generatedKeys = stmt.getGeneratedKeys()) {
    if (generatedKeys.next()) {
        return mapperName(generatedKeys, 1);
    } else {
        throw new IllegalStateException("Generated keys not found");
    }
}
```

Portanto, na implementação atual:

- O mapeador é invocado como `mapperName(ResultSet, int)`, com o `ResultSet` posicionado na primeira linha de chave gerada e a posição de coluna fixa em `1`.
- O retorno do mapeador deve ser atribuível ao tipo de retorno declarado do método DAO; a compilação do código gerado impõe isso.
- O método gerado é dono e fecha o `ResultSet` `generatedKeys` com try-with-resources. O mapeador deve ler da linha atual e não fechar nem avançar o result set.
- Se `generatedKeys.next()` for falso, `IllegalStateException("Generated keys not found")` é lançada antes de chamar o mapeador.

## Onde se aplica

- `@ResultSetMap` é usada apenas na geração de chave gerada de escrita (`WriteMethodGenerator.buildReturnPK`).
- Em métodos de leitura `@Query`, `@ResultSetMap` não tem efeito no mapeamento de resultado; use [`@FullColumnMap`](full-column-map.md) ou [`@ColumnMapRange`](column-map-range.md) para personalizar leitura.
- Para `@Command`, aplica-se ao caminho de retorno de chave gerada de métodos não void que não usam `returnRowsAffected = true`. `returnedDataNameOrIndex` em `INSERT` é o que configura `prepareStatement` para solicitar chaves geradas; sem ele, o comportamento de `getGeneratedKeys()` depende do driver.
- Não pode ser combinada com [`@FullColumnMap`](full-column-map.md): o processamento falha quando ambas estão presentes.
- A assinatura do método mapeador **não é validada pelo processador**; método ausente ou assinatura errada falha na compilação do código gerado.
- O método deve ser um método de instância concreto disponível no tipo DAO ou em um supertipo (por exemplo, um método `default` em interface).

## Exemplo

Do sample `InsertUserDAO`:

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

    default UUID toUUID(final ResultSet rs, final int columnIndex)
            throws SQLException {
        final var bb = ByteBuffer.wrap(rs.getBytes(columnIndex));
        final long mostSigBits = bb.getLong();
        final long leastSigBits = bb.getLong();
        return new UUID(mostSigBits, leastSigBits);
    }
}
```

O código gerado chama `toUUID(generatedKeys, 1)` depois que `generatedKeys.next()` retorna verdadeiro.

## Detalhes e limitações

- O argumento `int` é sempre `1` no gerador atual; o mapeador não recebe `returnedDataNameOrIndex` nem índice dinâmico.
- Com `@FullColumnMap`, o mapeador de coluna completa tem precedência e as duas anotações não podem ser combinadas.
- `@Command.returnedDataNameOrIndex` deve ser configurado no INSERT (ou a fábrica deve preparar as chaves) para solicitar chaves geradas. Para `UPDATE`/`DELETE`, o preparo de chaves geradas não é feito por seus geradores, embora o caminho não void possa chamar `getGeneratedKeys()`; trate retornos personalizados de chave nesses tipos de comando como dependentes do driver/não verificados.
- `typeCustomize` é ignorado quando `@ResultSetMap` está presente; o mapeador personalizado controla a leitura da chave gerada.

## Relacionados

- [`@Command`](command.md)
- [`@FullColumnMap`](full-column-map.md)
- [`@ColumnMapRange`](column-map-range.md)
- [Conversão de tipos](../features/type-conversion.md)

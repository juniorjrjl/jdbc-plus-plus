# `@InputParam`

[English](../../en/annotations/input-param.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.input.InputParam` configura como parâmetros de método ou propriedades de classe/DTO são lidos e mapeados para parâmetros SQL nomeados em statements `@Query` e `@Command`.

- `@Retention(SOURCE)`
- `@Target({FIELD, PARAMETER})`

Pode ser colocada em um parâmetro de método ou em um campo de uma classe/DTO/record usado como parâmetro de método.

## Atributos

| Atributo          | Tipo                     | Padrão       | Efeito                                                                                                                                                                                                                                                                                                                                   |
|-------------------|--------------------------|--------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `value`           | `String`                 | `""`         | Nome de um método acessor público sem argumentos que retorna o valor da propriedade quando ela não segue o padrão de getter. Em branco, o processador descobre o acessor automaticamente.                                                                                                                                                |
| `ignore`          | `boolean`                | `false`      | Exclui uma propriedade de classe/DTO do mapeamento de parâmetros SQL. Válido apenas em propriedades de classe; usar `ignore = true` em parâmetro simples direto do método é rejeitado no processamento.                                                                                                                                  |
| `statementField`  | `String`                 | `""`         | Sobrescreve o nome do parâmetro nomeado SQL para este parâmetro/propriedade. Em branco, o nome Java é convertido de camelCase para snake_case.                                                                                                                                                                                           |
| `enumMethodValue` | `String`                 | `"toString"` | Para parâmetros/propriedades enum, o método sem argumentos invocado para obter o valor vinculado ao JDBC. O método deve existir no enum; seu tipo de retorno determina o setter JDBC.                                                                                                                                                    |
| `typeCustomize`   | `JDBCITypeConverterEnum` | `NONE`       | Sobrescreve o setter `PreparedStatement` usado para vincular este parâmetro ou propriedade de classe. A string de tipo do enum seleciona o setter (por exemplo `LONG` gera `setLong`); para enums, um `typeCustomize` explícito tem precedência sobre o tipo de vinculação inferido de `enumMethodValue`. `NONE` mantém o tipo inferido. |

### Resolução de acessor para propriedades de classe

Para campos privados não estáticos de uma classe/DTO/record:

1. Se `value` não for vazio, o processador usa diretamente esse nome de método (invoca `fieldAccessor()` no objeto pai em tempo de execução).
2. Se `value` for vazio, o processador procura métodos públicos sem argumentos com tipo de retorno exatamente igual ao tipo do campo. Aceita, em ordem de prioridade:
   - método cujo nome é igual ou ignora maiúsculas/minúsculas em relação ao nome da propriedade;
   - `get<Propriedade>` ou `is<Propriedade>`;
   - qualquer método cujo nome termine com o nome da propriedade (sem diferenciar maiúsculas/minúsculas) e tenha o tipo de retorno correspondente.
3. Se nenhum método correspondente for encontrado, o processamento falha com mensagem de que a classe não possui método público válido para acessar a propriedade.

Componentes de record funcionam por meio dos métodos acessores gerados (o nome do componente corresponde ao nome do campo).

### Extração de enum

Quando o tipo do parâmetro/propriedade é enum, o processador procura um método membro com o nome indicado por `enumMethodValue` (`toString` por padrão). O tipo de retorno do método determina a vinculação:

```java
enum CategoryTypeEnum {
    TECHNOLOGY("technology");

    private final String value;

    CategoryTypeEnum(String value) { this.value = value; }

    public String getEnumNameLowerCase() { return value; }
}
```

- `enumMethodValue = "ordinal"` vincula o `int` retornado por `Enum.ordinal()` usando `setInt`.
- `enumMethodValue = "toString"` (padrão) vincula a representação string padrão usando `setString`.
- `enumMethodValue = "getEnumNameLowerCase"` invoca esse método e vincula seu retorno `String` com `setString`.

## Regras de estrutura de parâmetros

O processador aceita duas formas de parâmetros de método:

1. **Somente parâmetros simples:** zero ou mais parâmetros de tipos simples (primitivos, wrappers, `String`, tipos temporais, `UUID`, enums, arrays/coleções de tipos simples).
2. **Um parâmetro classe/DTO/record:** deve ser o único parâmetro do método. Arrays e coleções de elementos de classe também são tratados como forma de parâmetro classe.

Misturar parâmetro classe com outros parâmetros, ou declarar mais de um parâmetro classe, falha no processamento com `"A method ... must receive 1 class param or many simple type params"`.

Para parâmetros classe, apenas campos `private` não estáticos declarados diretamente na classe são extraídos, recursivamente para objetos/coleções/arrays aninhados. Anotar um parâmetro simples direto com `ignore = true` falha com erro explícito.

A validação de parâmetros compara placeholders do statement e parâmetros do método/propriedades do DTO:

- Todo parâmetro nomeado SQL deve resolver para um parâmetro de método ou propriedade DTO.
- Todo parâmetro de método/propriedade DTO não ignorado deve ser referenciado pelo SQL.
- Parâmetros ausentes/não usados causam erros de processamento de anotações.

## Exemplos

Nome de campo DTO e campos ignorados:

```java
public class CategoryFilterMappedClass {
    private final Long id;

    @InputParam(statementField = "category_name")
    private final String name;

    @InputParam(ignore = true)
    private final String ignored;

    // construtor, getters...
}
```

Uso em uma consulta:

```java
@Query(value = """
        SELECT id, name
          FROM categories
         WHERE id = :id:
           AND name = :category_name:
        """)
CategorySelectRecordDTO findRecordByMappedFilter(CategoryFilterMappedClass filter)
        throws SQLException;
```

Nome de getter personalizado para campo DTO:

```java
public class CategoryDto {
    @InputParam(value = "readName", statementField = "name")
    private String name;

    public String readName() {
        return name;
    }
}
```

Parâmetro enum:

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertCategory(
        @InputParam(statementField = "priority", enumMethodValue = "ordinal")
        CategoryTypeEnum categoryOrder,
        @InputParam(statementField = "name")
        CategoryTypeEnum categoryName) throws SQLException;
```

Método personalizado de enum:

```java
@Command(value = "INSERT INTO categories (name) VALUES (:name:)")
void insertCategory(
        @InputParam(statementField = "name", enumMethodValue = "getEnumNameLowerCase")
        CategoryTypeEnum category) throws SQLException;
```

Sobrescrita explícita do tipo de entrada:

```java
@Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
void insertCategory(
        String name,
        @InputParam(typeCustomize = JDBCITypeConverterEnum.LONG) Long priority) throws SQLException;
// Vincula priority com setLong(2, priority) em vez de setObject.
```

## Detalhes e limitações

- **`typeCustomize` sobrescreve apenas a seleção do setter.** Ele seleciona o método `PreparedStatement.set*` gerado para parâmetros simples, propriedades de DTO e extração de enum; não converte o valor vinculado. O setter selecionado precisa aceitar o tipo Java da expressão vinculada, caso contrário a compilação do código gerado falha. Veja [Conversão de tipos](../features/type-conversion.md).
- **`value` em parâmetros simples diretos:** para parâmetros simples não enum diretos o processador vincula o próprio valor do parâmetro (usando `name` ou `statementField`), não um getter personalizado. `value` é efetivo em acessores de propriedades de classe/DTO/record.
- Para propriedade DTO que é enum, o acessor explícito de `value` (ou descoberto) é chamado e então o método do enum é invocado no enum retornado.
- `statementField` é comparado com os nomes dos parâmetros nomeados SQL. Mantenha-o como o nome SQL exato; nomes padrão são camelCase convertido para snake_case.
- `ignore = true` é apenas para propriedades de classe/DTO. Propriedades ignoradas são removidas antes da validação de parâmetros SQL.
- A validação de parâmetros é estrita; não há opção para deixar placeholders SQL não vinculados.
- Para vinculação personalizada de todo/parte de um statement, use [`@InputMap`](input-map.md) / [`@InputMapRange`](input-map.md).
- Para fábricas de statement, a vinculação de parâmetros é feita pelo método fábrica, então o código gerado não aplica vinculações `@InputParam` (a fábrica recebe os parâmetros brutos do método).

## Relacionados

- [`@Query`](query.md)
- [`@Command`](command.md)
- [`@InputMap`](input-map.md)
- [`@PropStrategy`](prop-strategy.md)
- [Fábrica de statement](../features/statement-factory.md)
- [Conversão de tipos](../features/type-conversion.md)

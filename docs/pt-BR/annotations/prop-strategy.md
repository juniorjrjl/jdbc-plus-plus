# `@PropStrategy`

[English](../../en/annotations/prop-strategy.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.output.PropStrategy` configura como uma classe de resultado é populada a partir de um result set de `@Query`. Ela mapeia campos, parâmetros de construtor, parâmetros de fábrica estática ou propriedades de builder para colunas de resultado e seleciona nomes personalizados de setter/builder setter, propriedades ignoradas, índices de coluna e uma sobrescrita de tipo de resultado.

- `@Retention(SOURCE)`
- `@Target({PARAMETER, FIELD})`

## Atributos

| Atributo         | Tipo                     | Padrão  | Efeito                                                                                                                                                                                                                                                                                                    |
|------------------|--------------------------|---------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `value`          | `String`                 | `""`    | Nome de método setter personalizado para mapeamento `SETTER`, ou nome exato do setter do builder para mapeamento `BUILDER`. Em branco no `SETTER`, o processador usa `set<Campo>` ou um método alternativo com o nome do campo; em branco no `BUILDER`, aplica a convenção de prefixo/sufixo do builder. Não é usado no mapeamento por construtor ou fábrica estática. |
| `resultSetIndex` | `int`                    | `-1`    | Índice de coluna do result set baseado em 1. `-1` (ou qualquer índice omitido quando o modo índice não está ativo) seleciona acesso por nome.                                                                                                                                                             |
| `ignore`         | `boolean`                | `false` | Exclui o campo do mapeamento de resultado. A anotação ainda deve estar no campo para o processador ignorá-lo.                                                                                                                                                                                             |
| `typeCustomize`  | `JDBCITypeConverterEnum` | `NONE`  | Sobrescreve o getter `ResultSet` usado para ler esta propriedade. A string de tipo do enum seleciona o getter (por exemplo `STRING` gera `getString`). Aplica-se ao mapeamento `SETTER`, `BUILDER`, `CONSTRUCTOR` e `STATIC_FACTORY`. `NONE` usa o getter selecionado pelo tipo declarado do campo de resultado, campo do builder, parâmetro de construtor ou parâmetro de fábrica. |

## Onde se aplica

### Mapeamento por setter (classes)

`@ResultBuildStrategy(SETTER)` é o padrão para resultado `@Query` de classe. Todo campo declarado diretamente na classe de resultado deve ser anotado com `@PropStrategy`, inclusive campos ignorados.

- A classe precisa de construtor sem argumentos.
- Campos não ignorados precisam de setter público declarado na classe de resultado.
- Se `value` não for vazio, o código gerado chama esse nome de método com o valor mapeado da coluna. O processador não valida o tipo de parâmetro do método no processamento; a compilação do código gerado impõe a assinatura.
- Se `value` for vazio, o processador procura:
  1. método público chamado `set<NomeDoCampo>` com um parâmetro exatamente do tipo do campo;
  2. caso não exista, método público chamado exatamente `<nomeDoCampo>` com um parâmetro exatamente do tipo do campo.
- Sem setter correspondente, o processamento falha com mensagem orientando criar um setter ou configurar `@PropStrategy`.
- Falta de `@PropStrategy` em qualquer campo declarado falha no processamento com `"@PropStrategy annotation must not be null"`.

### Mapeamento por builder (`BUILDER`)

`BUILDER` mapeia colunas para uma API builder configurada com [`@ResultBuildStrategy`](result-build-strategy.md). `@PropStrategy` é opcional nos campos de instância declarados do tipo builder; quando a anotação é omitida, o processador deriva o setter do builder a partir do nome do campo do builder e da convenção de prefixo/sufixo configurada. Campos da classe de resultado não são inspecionados para o mapeamento builder e não há fallback para anotações em campos da classe de resultado.

- `ignore = true` exclui o campo do builder do mapeamento por builder; campos internos do builder precisam ser ignorados explicitamente.
- Um `value` não vazio especifica o nome exato do método setter do builder e sobrescreve a convenção de prefixo/sufixo.
- `resultSetIndex` participa da seleção do modo índice com as mesmas regras do mapeamento setter, exceto que campos do builder sem `@PropStrategy` continuam mapeados e simplesmente contam como uso do modo nome.
- `typeCustomize` sobrescreve o getter `ResultSet` para o campo mapeado do builder.
- Falta de `@PropStrategy` **não** falha o processamento no mapeamento por builder.
- Campos do builder não precisam corresponder a campos da classe de resultado; apenas campos não estáticos declarados no builder são considerados.

### Mapeamento por construtor (records e classes `CONSTRUCTOR`)

`CONSTRUCTOR` mapeia colunas para parâmetros do construtor na ordem de declaração, começando na coluna `1`. `@PropStrategy` não é obrigatória em parâmetros de construtor; quando presente, apenas `typeCustomize` é usado (para selecionar o getter `ResultSet`). Os outros atributos não são usados no mapeamento por construtor. Veja [`@ResultBuildStrategy`](result-build-strategy.md).

### Mapeamento por fábrica estática (`STATIC_FACTORY`)

`STATIC_FACTORY` mapeia colunas para os parâmetros do método de fábrica configurado na ordem de declaração, começando na coluna `1`, usando as mesmas regras posicionais de `CONSTRUCTOR`. `@PropStrategy` não é obrigatória em parâmetros de fábrica; quando presente, apenas `typeCustomize` é usado para selecionar o getter `ResultSet`. Os outros atributos não são usados no mapeamento de fábrica. Veja [`@ResultBuildStrategy`](result-build-strategy.md).

### Modo por nome de coluna versus índice

- **Modo nome:** usado quando todo campo declarado tem `@PropStrategy` e pelo menos um campo não ignorado usa o padrão/omissão `resultSetIndex = -1`. Todos os campos mapeados então leem colunas por nome; índices explícitos em outros campos são ignorados. Nomes de campo são convertidos de camelCase para snake_case (`createdAt` → `"created_at"`). Use aliases SQL quando o nome da coluna não corresponder ao snake_case do campo.
- **Modo índice (setter):** ativo quando todo campo declarado tem `@PropStrategy` e todo campo não ignorado tem índice explícito diferente de `-1` (campos ignorados podem omitir ou usar `-1`). O índice mínimo deve ser `1` e o conjunto de índices deve cobrir uma faixa contígua de `1` até o máximo. Índices são baseados em 1 e validados apenas para faixa/cobertura; índices duplicados não são rejeitados pelo processador, então evite-os.
- **Modo índice (builder):** ativo quando todo campo mapeado não ignorado do builder tem índice explícito diferente de `-1`; falta de `@PropStrategy` no campo do builder conta como não uso de índice. A validação de mínimo, contiguidade e índices baseados em 1 segue as mesmas regras do modo setter.
- Falta de `@PropStrategy` em qualquer campo declarado sempre falha no processamento para mapeamento setter (mesmo que o campo seria ignorado), com `"@PropStrategy annotation must not be null"`. O mapeamento builder não exige a anotação.
- Erros de modo índice são reportados no processamento, por exemplo quando o mínimo não é `1` ou quando há lacunas na sequência.

## Exemplos

Setters padrão por nome de coluna:

```java
public class CategorySelectClassDTO {
    @PropStrategy
    private long id;
    @PropStrategy
    private String name;
    @PropStrategy
    private Long priority;
    @PropStrategy
    private OffsetDateTime createdAt;
    @PropStrategy
    private OffsetDateTime updatedAt;

    public void setId(long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setPriority(Long priority) { this.priority = priority; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
```

Método setter personalizado:

```java
public class CategoryCustomSetterClassDTO {
    @PropStrategy(value = "changeId")
    private long id;

    public void changeId(final long id) {
        this.id = id;
    }
    // demais campos anotados com @PropStrategy...
}
```

Mapeamento por índice:

```java
public class CategoryIndexedClassDTO {
    @PropStrategy(resultSetIndex = 1)
    private long id;
    @PropStrategy(resultSetIndex = 2)
    private String name;
    @PropStrategy(resultSetIndex = 3)
    private Long priority;
    @PropStrategy(resultSetIndex = 4)
    private OffsetDateTime createdAt;
    @PropStrategy(resultSetIndex = 5)
    private OffsetDateTime updatedAt;
    // setters...
}
```

Campo ignorado com setters personalizados e índices:

```java
public class CategoryInsertedCustomSetterDTO {
    @PropStrategy(ignore = true)
    private Long id;
    @PropStrategy(resultSetIndex = 1, value = "changeName")
    private String name;
    @PropStrategy(resultSetIndex = 2, value = "changePriority")
    private int priority;
    @PropStrategy(resultSetIndex = 3, value = "changeCreatedAt")
    private OffsetDateTime createdAt;
    @PropStrategy(resultSetIndex = 4, value = "changeUpdatedAt")
    private OffsetDateTime updatedAt;

    public void changeName(String name) { this.name = name; }
    public void changePriority(int priority) { this.priority = priority; }
    public void changeCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public void changeUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
```

Mapeamento builder com anotações nos campos do builder:

```java
public class CategoryBuilderDTO {
    private long id;
    private String name;

    public static Builder builder() { ... }

    public static class Builder {
        @PropStrategy(resultSetIndex = 1)
        private long id;
        @PropStrategy(value = "customName", typeCustomize = JDBCITypeConverterEnum.STRING)
        private String name;
        @PropStrategy(ignore = true)
        private String internalState;

        public Builder id(long id) { ... }
        public Builder customName(String name) { ... }
        public CategoryBuilderDTO build() { ... }
    }
}
```

## Regras e limitações

- `@PropStrategy` é usada apenas no mapeamento de leitura `@Query`; não configura parâmetros de escrita `@Command` nem mapeamento de chave gerada.
- Campos herdados de superclasse não são escaneados. O mapeamento `SETTER` processa campos declarados diretamente na classe de resultado; o mapeamento `BUILDER` processa campos não estáticos declarados no tipo builder.
- No modo nome, um `getter` não é usado para ler o result set; o mapeamento é guiado pelo nome do campo e pelo método setter configurado.
- Para `SETTER`, o processador não valida existência/assinatura do setter personalizado além da busca de método para `value`; assinatura errada aparece como falha de compilação do código gerado. Para `BUILDER`, o processador valida em tempo de processamento a visibilidade, aridade, retorno fluente e compatibilidade do parâmetro do setter do builder.
- **`typeCustomize` sobrescreve apenas a seleção do getter.** Ele seleciona o método `ResultSet.get*` gerado no mapeamento setter, builder (nos campos do builder), por construtor e por fábrica estática; não converte o valor lido. O getter selecionado deve retornar um tipo atribuível ao parâmetro do setter, do setter do builder, do construtor ou da fábrica, caso contrário a compilação do código gerado falha. `@FullColumnMap` ignora este atributo; segmentos personalizados de `@ColumnMapRange` usam seu mapeador em vez do getter selecionado.
- Getters de wrappers como `Integer`/`Long` usam `ResultSet.getInt`/`getLong`, então o tratamento de nulo JDBC segue o getter primitivo; verifique o comportamento de nulo no seu driver.

## Relacionados

- [`@Query`](query.md)
- [`@ResultBuildStrategy`](result-build-strategy.md)
- [`@ColumnMapRange`](column-map-range.md)
- [`@FullColumnMap`](full-column-map.md)
- [Conversão de tipos](../features/type-conversion.md)

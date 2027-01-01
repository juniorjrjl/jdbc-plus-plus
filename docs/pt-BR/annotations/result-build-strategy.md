# `@ResultBuildStrategy`

[English](../../en/annotations/result-build-strategy.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.method.read.ResultBuildStrategy` configura como resultados de `@Query` são construídos: por construtor, por setters, por API builder, por método estático de fábrica ou como valor simples, e qual implementação concreta de coleção é usada em tipos de retorno de coleção.

- `@Retention(SOURCE)`
- `@Target(METHOD)` — aplica-se apenas a métodos `@Query`.

## Atributos

| Atributo                         | Tipo                          | Padrão                   | Efeito                                                                           |
|----------------------------------|-------------------------------|--------------------------|----------------------------------------------------------------------------------|
| `value`                          | `ResultBuildStrategyType`     | obrigatório (sem padrão) | Estratégia de mapeamento: `CONSTRUCTOR`, `SETTER`, `STATIC_FACTORY`, `BUILDER` ou `SIMPLE_RESULT`. |
| `factoryMethod`                  | `String`                      | `""`                     | Nome do método estático público de fábrica usado quando `value` é `STATIC_FACTORY`. Obrigatório para essa estratégia; valores em branco são rejeitados. Ignorado para outras estratégias. |
| `builderFactoryMethod`           | `String`                      | `"builder"`              | Nome do método estático público que retorna o builder na classe de resultado, usado quando `value` é `BUILDER`. Valores em branco são rejeitados. Ignorado para outras estratégias. |
| `builderSetterPrefix`            | `String`                      | `""`                     | Prefixo para nomes derivados dos setters do builder quando `value` é `BUILDER`. Ignorado para outras estratégias. |
| `builderSetterSuffix`            | `String`                      | `""`                     | Sufixo para nomes derivados dos setters do builder quando `value` é `BUILDER`. Ignorado para outras estratégias. |
| `builderTerminalMethod`          | `String`                      | `"build"`                | Nome do método terminal público sem argumentos do builder que retorna o resultado quando `value` é `BUILDER`. Valores em branco são rejeitados. Ignorado para outras estratégias. |
| `collectionImplementationResult` | `Class<? extends Collection>` | `Collection.class`       | Implementação concreta de coleção para métodos de consulta que retornam coleção. |

### `value` — `ResultBuildStrategyType`

| Valor            | Significado                                                                                                                                         |
|------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------|
| `CONSTRUCTOR`    | Instancia a classe de resultado usando um construtor público e passa os valores do result set como argumentos do construtor.                        |
| `SETTER`         | Instancia a classe de resultado com seu construtor sem argumentos e chama setters para cada campo mapeado.                                          |
| `STATIC_FACTORY` | Cria o resultado chamando o método estático público de fábrica configurado na própria classe de resultado, passando os valores do result set como argumentos da fábrica. |
| `BUILDER`        | Obtém um builder da classe de resultado, chama um setter fluente por propriedade mapeada e chama o método terminal para criar o resultado.             |
| `SIMPLE_RESULT`  | Trata o resultado como um valor simples em vez de uma classe de resultado.                                                                          |

#### Seleção padrão

- **Records** usam mapeamento `CONSTRUCTOR` por padrão. `STATIC_FACTORY` e `BUILDER` explícitos são respeitados em records; outros `value` explícitos são ignorados em records, pois a detecção de record seleciona `CONSTRUCTOR`.
- **Classes** usam o `value` da anotação quando presente; caso contrário, o padrão é `SETTER`. `SIMPLE_RESULT` explícito em uma classe que não é record direciona diretamente para o tratamento de resultado simples, sem construir estratégias de construtor, fábrica, setter ou builder.
- **Fábrica estática** exige `value = STATIC_FACTORY` explícito e `factoryMethod` não vazio. Pode ser usada com classes e records.
- **Builder** exige `value = BUILDER` explícito. Pode ser usado com classes e records que exponham uma API builder compatível.
- **Tipos simples/escalares** (primitivos, wrappers, `String`, `BigDecimal`, `BigInteger`, `java.util.Date`, `UUID`, tipos temporais e enums) são tratados automaticamente como resultados simples. `@ResultBuildStrategy` não é obrigatória e não altera esse caminho.
- Coleções de elementos simples também são tratadas como resultados simples.
- `@FullColumnMap` ignora completamente `@ResultBuildStrategy`.

### `collectionImplementationResult`

Usado apenas quando o método `@Query` retorna um tipo genérico de coleção como `List<T>`, `Set<T>` ou `Collection<T>`.

- Se omitido, o processador mantém o tipo de retorno declarado e instancia `ArrayList` para `List`/`Collection` e `HashSet` para `Set` (ou usa um tipo concreto de coleção declarado como está).
- Quando uma classe concreta como `LinkedList.class` ou `LinkedHashSet.class` é fornecida, o código gerado cria e retorna essa implementação (o tipo de retorno do método gerado pode se tornar o tipo concreto, uma sobrescrita covariante válida da interface declarada).
- Se `Collection.class` (o padrão) for resolvido para a interface `Collection`, o gerador recai no comportamento do tipo de retorno do método.
- O atributo é significativo mesmo em records, porque o mapeamento dos elementos ainda usa construtor ou fábrica estática explícita enquanto o contêiner pode ser personalizado.


## Exemplos

Mapeamento padrão por construtor para record:

```java
@Query(value = "SELECT id, name, priority, created_at, updated_at FROM categories WHERE id = :id:")
CategorySelectRecordDTO findRecordById(long id) throws SQLException;
```

Mapeamento padrão por setter para classe:

```java
@Query(value = "SELECT id, name, priority, created_at, updated_at FROM categories WHERE name = :name:")
CategorySelectClassDTO findClassByName(String name) throws SQLException;
```

Estratégia setter com implementação de coleção personalizada:

```java
@Query(value = "SELECT id, name, priority, created_at, updated_at FROM categories ORDER BY id")
@ResultBuildStrategy(value = SETTER, collectionImplementationResult = LinkedList.class)
List<CategorySelectClassDTO> findAllClassesAsLinkedList() throws SQLException;
```

Estratégia construtor (records) com implementação de conjunto personalizada:

```java
@Query(value = "SELECT id, name, priority, created_at, updated_at FROM categories")
@ResultBuildStrategy(value = CONSTRUCTOR, collectionImplementationResult = LinkedHashSet.class)
Set<CategorySelectRecordDTO> findAllRecordsAsLinkedHashSet() throws SQLException;
```

Estratégia de fábrica estática:

```java
public record CategoryStaticFactoryDTO(long id, String name) {
    public static CategoryStaticFactoryDTO from(long id, String name) {
        return new CategoryStaticFactoryDTO(id, name);
    }
}

@Query(value = "SELECT id, name FROM categories WHERE id = :id:")
@ResultBuildStrategy(value = STATIC_FACTORY, factoryMethod = "from")
CategoryStaticFactoryDTO findClassByIdWithStaticFactory(long id) throws SQLException;
```

Estratégia builder com convenções padrão (`builder`, setters com nome da propriedade, `build`):

```java
public class CategoryBuilderDTO {
    private long id;
    private String name;

    private CategoryBuilderDTO(Builder builder) { ... }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private long id;
        private String name;

        public Builder id(long id) { this.id = id; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public CategoryBuilderDTO build() { ... }
    }
}

@Query(value = "SELECT id, name FROM categories WHERE id = :id:")
@ResultBuildStrategy(BUILDER)
CategoryBuilderDTO findBuilderById(long id) throws SQLException;
```

Estratégia builder com convenções personalizadas e sobrescrita por campo do builder:

```java
public class CategoryCustomBuilderDTO {
    private long id;
    private String name;

    public static CustomBuilder newBuilder() { ... }

    public static class CustomBuilder {
        private long id;
        @PropStrategy(value = "customName")
        private String name;

        public CustomBuilder withIdValue(long id) { ... }
        public CustomBuilder customName(String name) { ... }
        public CategoryCustomBuilderDTO create() { ... }
    }
}

@Query(value = "SELECT id, name FROM categories WHERE id = :id:")
@ResultBuildStrategy(
        value = BUILDER,
        builderFactoryMethod = "newBuilder",
        builderSetterPrefix = "with",
        builderSetterSuffix = "Value",
        builderTerminalMethod = "create"
)
CategoryCustomBuilderDTO findCustomBuilderById(long id) throws SQLException;
```

## Detalhes do comportamento das estratégias

### CONSTRUCTOR

- A classe de resultado deve ter **exatamente um construtor público com pelo menos um parâmetro**; caso contrário o processamento falha com mensagem solicitando construtor público com parâmetros / apenas um construtor.
- Os valores são mapeados para os parâmetros do construtor na ordem dos parâmetros, começando na posição `1`. As colunas SQL devem ser selecionadas na mesma ordem dos parâmetros do construtor; nomes não são usados para casar argumentos.
- `@PropStrategy` em parâmetro de construtor é opcional; quando presente, apenas `typeCustomize` é usado (para selecionar o getter `ResultSet`). Os outros atributos não são usados no mapeamento por construtor.
- Records usam automaticamente o construtor canônico.

### STATIC_FACTORY

- `factoryMethod` deve ser não vazio quando `value` é `STATIC_FACTORY`; caso contrário o processamento falha.
- A classe de resultado deve declarar **exatamente um método** com o nome configurado. Método ausente, múltiplos métodos com esse nome, método não `public`, não `static`, abstrato, sem parâmetros ou com retorno incompatível falham no processamento.
- O método de fábrica deve ser `public static`, não abstrato, ter pelo menos um parâmetro e retornar o tipo de resultado ou um tipo atribuível a ele.
- Os valores são mapeados para os parâmetros da fábrica na ordem dos parâmetros, começando na posição `1`, do mesmo modo que `CONSTRUCTOR`. As colunas SQL devem ser selecionadas na mesma ordem; nomes não são usados para casar argumentos.
- `@PropStrategy` em parâmetro da fábrica é opcional; quando presente, apenas `typeCustomize` é usado (para selecionar o getter `ResultSet`). Os outros atributos não são usados no mapeamento da fábrica.
- Posições de `@ColumnMapRange` correspondem aos parâmetros da fábrica na ordem de declaração, e os resultados do mapeador são passados como argumentos da fábrica.
- Funciona com resultado único, `Optional<T>` e coleções; a personalização do contêiner de coleção segue `collectionImplementationResult`.

### SETTER

- A classe de resultado deve ter construtor sem argumentos.
- Todo campo da classe de resultado deve estar anotado com `@PropStrategy`; anotação ausente falha no processamento com `"@PropStrategy annotation must not be null"`.
- Campos não ignorados precisam de setter público: método personalizado de `PropStrategy.value()`, `set<NomeDoCampo>(fieldType)` ou método alternativo com exatamente o nome do campo e tipo de parâmetro correspondente.
- Por padrão as colunas são lidas por nome, convertendo o nome do campo de camelCase para snake_case (`createdAt` → `"created_at"`). Se o acesso por índice estiver habilitado, todos os mapeamentos usam índices de coluna sequenciais baseados em 1. Veja [`@PropStrategy`](prop-strategy.md) para as regras exatas do modo índice.

### BUILDER

- O mapeamento builder é explícito via `value = BUILDER`; `@ResultBuildStrategy` no método `@Query` é obrigatória para selecioná-lo.
- O tipo de resultado deve ser uma classe ou record declarado, sem variáveis de tipo ou wildcards não resolvidos.
- As propriedades vêm dos **campos de instância não estáticos declarados** no tipo builder; campos herdados do builder não são escaneados e campos da classe de resultado não são inspecionados para o mapeamento builder. Pelo menos um campo não estático declarado no builder deve existir (um builder sem campos falha no processamento). Campos do builder anotados com `@PropStrategy(ignore = true)` são ignorados. Campos do builder não precisam corresponder a campos da classe de resultado; campos internos do builder que não devem ser mapeados precisam ser anotados com `ignore = true`.
- `@PropStrategy` é **opcional** nos campos do builder. Quando presente, `ignore`, `typeCustomize`, `resultSetIndex` e um `value` não vazio se aplicam a esse campo do builder; um `value` não vazio especifica o nome exato do método setter do builder e sobrescreve a convenção de prefixo/sufixo. Anotações em campos da classe de resultado não têm efeito no mapeamento builder; não há fallback para anotações da classe de resultado.
- O método de fábrica configurado (`builderFactoryMethod`, padrão `builder`) deve existir exatamente uma vez na classe de resultado, ser `public static` e não abstrato, não ter parâmetros e retornar um tipo builder público. Métodos de fábrica genéricos são suportados quando declaram a mesma quantidade e ordem de parâmetros de tipo do que o tipo de resultado parametrizado; o código gerado fornece argumentos de tipo explícitos.
- O tipo builder é resolvido do tipo de retorno da fábrica (substituindo argumentos de tipo genéricos do alvo). Deve ser um tipo declarado público, sem variáveis de tipo ou wildcards não resolvidos. Seus parâmetros de tipo, se houver, devem estar totalmente parametrizados.
- O método terminal (`builderTerminalMethod`, padrão `build`) deve ter exatamente um método válido com esse nome, público, não estático, não abstrato e sem parâmetros, retornando o tipo de resultado ou um tipo atribuível a ele.
- Para cada campo mapeado do builder, o processador procura um setter do builder pelo nome usando o nome do campo do builder como nome da propriedade:
  - `@PropStrategy.value()` em branco: `nomeDaPropriedade + sufixo` quando `builderSetterPrefix` está vazio; caso contrário `prefixo + capitalize(nomeDaPropriedade) + sufixo`;
  - `@PropStrategy.value()` não vazio: exatamente esse nome de método.
- Um setter do builder deve ser um método de instância `public`, não estático, não abstrato, com um parâmetro, retornando o tipo builder (ou um tipo atribuível a ele). O tipo do parâmetro deve ser compatível com o tipo do campo mapeado (boxing permitido), exceto quando `@PropStrategy(typeCustomize = ...)` sobrescreve o tipo do getter. Setter ausente, assinatura incompatível ou múltiplos overloads compatíveis falham no processamento.
- Nome de coluna e modo índice seguem as mesmas regras do mapeamento setter sobre campos declarados não ignorados do builder: por padrão lê colunas por nome (camelCase do campo do builder para snake_case); o modo índice é ativado quando todo campo mapeado do builder tem `resultSetIndex` explícito diferente de `-1`, exige índice mínimo `1` e cobertura contígua de `1..máximo`.
- O código gerado lê os valores mapeados em variáveis locais e então produz o resultado em uma única expressão encadeada de builder terminando no método terminal. As APIs builder podem ser escritas à mão ou geradas por outra ferramenta de tempo de compilação visível ao `javac`; esta biblioteca não adiciona dependência de nenhuma biblioteca de builder. O processador lê os campos e anotações do builder expostos pelo modelo do compilador Java e não descobre nem copia anotações para membros gerados do builder (por exemplo, builders gerados pelo Lombok).
- Posições de `@ColumnMapRange` correspondem às propriedades mapeadas do builder na ordem de declaração dos campos do builder (campos ignorados excluídos). `@FullColumnMap` ignora o mapeamento builder.

### SIMPLE_RESULT

- O processador seleciona tratamento de resultado simples automaticamente para tipos de retorno simples/escalares e coleções de elementos simples.
- Resultados simples são lidos da coluna `1` do result set usando o getter interno do tipo de retorno/elemento (veja [Conversão de tipos](../features/type-conversion.md)). O SQL deve selecionar o valor escalar como primeira coluna; colunas adicionais são ignoradas.
- Um resultado simples único é retornado diretamente quando existe linha. Se não existir linha, tipos de retorno de referência retornam `null` e tipos primitivos retornam o padrão do primitivo (`false`, `0`, `0L`, `0.0f`, `0.0d` ou `'\0'`).
- `Optional<T>` de tipo simples retorna `Optional.of(valor)` quando existe linha e `Optional.empty()` caso contrário.
- Uma coleção de elementos simples percorre as linhas, lê a coluna `1` de cada linha, adiciona o valor à coleção e retorna uma coleção vazia quando não há linhas.
- `@ResultBuildStrategy(SIMPLE_RESULT)` explícito em uma classe que não é record força o caminho de resultado simples sem construir estratégias de construtor, fábrica ou setter, portanto requisitos de `@PropStrategy`, setter e construtor sem argumentos não se aplicam. Para tipo de retorno classe, a leitura usa `ResultSet.getObject(1, Type.class)`, o que depende do suporte do driver.
- Records usam `CONSTRUCTOR` para `SIMPLE_RESULT`, `SETTER` e estratégias omitidas; `STATIC_FACTORY` e `BUILDER` explícitos sobrescrevem o mapeamento por construtor de records. `SIMPLE_RESULT` em record não tem efeito.
- `@FullColumnMap` ignora o tratamento de resultado simples.

## Detalhes e limitações

- `@ResultBuildStrategy` é lida apenas para `@Query`; colocá-la em `@Command` não tem efeito documentado.
- O processador não valida se `collectionImplementationResult` é atribuível à interface de coleção declarada; uma classe incompatível falha na compilação do código gerado.
- Records usam `CONSTRUCTOR` por padrão porque a detecção de record tem precedência sobre `SETTER` e `SIMPLE_RESULT` explícitos; `STATIC_FACTORY` e `BUILDER` explícitos são respeitados em records, e a implementação de coleção continua sendo usada.
- `@FullColumnMap` sobrescreve todo o mapeamento de resultado e ignora esta anotação.
- Para mapeamento por nome de coluna, aliases SQL podem atender campos cujo nome camelCase não converte diretamente para o nome da coluna SQL (o sample usa `SELECT id AS category_id, ...` para um DTO indexado e camelCase→snake_case padrão para mapeamento por campo).
- Falta de setters públicos/construtor sem argumentos, múltiplos construtores públicos, parâmetros de construtor ausentes, métodos estáticos de fábrica ausentes/inválidos ou fábrica, setters de builder ou método terminal ausentes/inválidos produzem erros de processamento de anotações, não erros em tempo de execução.
- A descoberta do builder usa apenas o modelo do compilador Java (`javax.lang.model`) e lê os campos de instância declarados no tipo builder; campos da classe de resultado nunca são inspecionados para o mapeamento builder. Anotações Lombok ou qualquer biblioteca específica de geração de builders não são exigidas nem referenciadas pelo código gerado, e não há mecanismo para descobrir ou copiar anotações de membros gerados do builder.

## Relacionados

- [`@Query`](query.md)
- [`@PropStrategy`](prop-strategy.md)
- [`@ColumnMapRange`](column-map-range.md)
- [`@FullColumnMap`](full-column-map.md)
- [`@InputParam`](input-param.md)
- [Conversão de tipos](../features/type-conversion.md)

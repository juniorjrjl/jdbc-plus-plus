# `@ResultBuildStrategy`

[English](../../en/annotations/result-build-strategy.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.method.read.ResultBuildStrategy` configura como resultados de `@Query` são construídos: por construtor, por setters, por método estático de fábrica ou como valor simples, e qual implementação concreta de coleção é usada em tipos de retorno de coleção.

- `@Retention(SOURCE)`
- `@Target(METHOD)` — aplica-se apenas a métodos `@Query`.

## Atributos

| Atributo                         | Tipo                          | Padrão                   | Efeito                                                                           |
|----------------------------------|-------------------------------|--------------------------|----------------------------------------------------------------------------------|
| `value`                          | `ResultBuildStrategyType`     | obrigatório (sem padrão) | Estratégia de mapeamento: `CONSTRUCTOR`, `SETTER`, `STATIC_FACTORY` ou `SIMPLE_RESULT`. |
| `factoryMethod`                  | `String`                      | `""`                     | Nome do método estático público de fábrica usado quando `value` é `STATIC_FACTORY`. Obrigatório para essa estratégia; valores em branco são rejeitados. Ignorado para outras estratégias. |
| `collectionImplementationResult` | `Class<? extends Collection>` | `Collection.class`       | Implementação concreta de coleção para métodos de consulta que retornam coleção. |

### `value` — `ResultBuildStrategyType`

| Valor            | Significado                                                                                                                                         |
|------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------|
| `CONSTRUCTOR`    | Instancia a classe de resultado usando um construtor público e passa os valores do result set como argumentos do construtor.                        |
| `SETTER`         | Instancia a classe de resultado com seu construtor sem argumentos e chama setters para cada campo mapeado.                                          |
| `STATIC_FACTORY` | Cria o resultado chamando o método estático público de fábrica configurado na própria classe de resultado, passando os valores do result set como argumentos da fábrica. |
| `SIMPLE_RESULT`  | Trata o resultado como um valor simples em vez de uma classe de resultado.                                                                          |

#### Seleção padrão

- **Records** usam mapeamento `CONSTRUCTOR` por padrão. `STATIC_FACTORY` explícito é respeitado em records; outros `value` explícitos são ignorados em records, pois a detecção de record seleciona `CONSTRUCTOR`.
- **Classes** usam o `value` da anotação quando presente; caso contrário, o padrão é `SETTER`. `SIMPLE_RESULT` explícito em uma classe que não é record direciona diretamente para o tratamento de resultado simples, sem construir estratégias de construtor, fábrica ou setter.
- **Fábrica estática** exige `value = STATIC_FACTORY` explícito e `factoryMethod` não vazio. Pode ser usada com classes e records.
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

### SIMPLE_RESULT

- O processador seleciona tratamento de resultado simples automaticamente para tipos de retorno simples/escalares e coleções de elementos simples.
- Resultados simples são lidos da coluna `1` do result set usando o getter interno do tipo de retorno/elemento (veja [Conversão de tipos](../features/type-conversion.md)). O SQL deve selecionar o valor escalar como primeira coluna; colunas adicionais são ignoradas.
- Um resultado simples único é retornado diretamente quando existe linha. Se não existir linha, tipos de retorno de referência retornam `null` e tipos primitivos retornam o padrão do primitivo (`false`, `0`, `0L`, `0.0f`, `0.0d` ou `'\0'`).
- `Optional<T>` de tipo simples retorna `Optional.of(valor)` quando existe linha e `Optional.empty()` caso contrário.
- Uma coleção de elementos simples percorre as linhas, lê a coluna `1` de cada linha, adiciona o valor à coleção e retorna uma coleção vazia quando não há linhas.
- `@ResultBuildStrategy(SIMPLE_RESULT)` explícito em uma classe que não é record força o caminho de resultado simples sem construir estratégias de construtor, fábrica ou setter, portanto requisitos de `@PropStrategy`, setter e construtor sem argumentos não se aplicam. Para tipo de retorno classe, a leitura usa `ResultSet.getObject(1, Type.class)`, o que depende do suporte do driver.
- Records usam `CONSTRUCTOR` para `SIMPLE_RESULT`, `SETTER` e estratégias omitidas; apenas `STATIC_FACTORY` explícito sobrescreve o mapeamento por construtor de records. `SIMPLE_RESULT` em record não tem efeito.
- `@FullColumnMap` ignora o tratamento de resultado simples.

## Detalhes e limitações

- `@ResultBuildStrategy` é lida apenas para `@Query`; colocá-la em `@Command` não tem efeito documentado.
- O processador não valida se `collectionImplementationResult` é atribuível à interface de coleção declarada; uma classe incompatível falha na compilação do código gerado.
- Records usam `CONSTRUCTOR` por padrão porque a detecção de record tem precedência sobre `SETTER` e `SIMPLE_RESULT` explícitos; `STATIC_FACTORY` explícito é respeitado em records, e a implementação de coleção continua sendo usada.
- `@FullColumnMap` sobrescreve todo o mapeamento de resultado e ignora esta anotação.
- Para mapeamento por nome de coluna, aliases SQL podem atender campos cujo nome camelCase não converte diretamente para o nome da coluna SQL (o sample usa `SELECT id AS category_id, ...` para um DTO indexado e camelCase→snake_case padrão para mapeamento por campo).
- Falta de setters públicos/construtor sem argumentos, múltiplos construtores públicos, parâmetros de construtor ausentes ou métodos estáticos de fábrica ausentes/inválidos produzem erros de processamento de anotações, não erros em tempo de execução.

## Relacionados

- [`@Query`](query.md)
- [`@PropStrategy`](prop-strategy.md)
- [`@ColumnMapRange`](column-map-range.md)
- [`@FullColumnMap`](full-column-map.md)
- [`@InputParam`](input-param.md)
- [Conversão de tipos](../features/type-conversion.md)

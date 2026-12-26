# Resolvedor de parâmetros nomeados

[English](../../en/features/named-parameter-resolver.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Finalidade

`br.com.jdbcpp.api.dynamic.NamedParameterResolver` é uma classe utilitária pública final que converte parâmetros nomeados JDBC++ em uma string SQL para placeholders JDBC `?` padrão. Ela realiza apenas substituição textual; não cria statements, não vincula valores nem abre conexões.

É usada por [`DynamicQuery`](dynamic-query.md) em tempo de build. A interpretação SQL própria do processador para `@Query` e `@Command` segue as mesmas convenções de marcadores, mas métodos gerados não chamam essa classe pública diretamente.

## Construtor

A classe é `public final` com construtor privado; use seus métodos estáticos.

## Sintaxe dos marcadores

| Marcador   | Resolução                                                                                                                     |
|------------|-------------------------------------------------------------------------------------------------------------------------------|
| `:name:`   | Um placeholder `?`.                                                                                                           |
| `:name++:` | Lista entre parênteses separada por vírgula e espaço de placeholders `?`, um por valor configurado (por exemplo `(?, ?, ?)`). |

- `name` é composto por um ou mais caracteres de `[A-Za-z0-9_]`.
- Um `:` que não inicia um marcador válido é copiado sem alteração.
- Uma sequência iniciada por `:` e nome válido só é tratada como marcador quando imediatamente seguida por `:` (valor único) ou `++:` (multi-valor). Caso contrário, o texto escaneado é copiado sem alteração.
- Texto fora de marcadores, espaços, pontuação SQL e outros dois-pontos são preservados exatamente.
- Um tamanho multi-valor `0` é não negativo e resolve para `()`.

## Métodos estáticos

| Método                                                                          | Comportamento                                                                                                                                                                                                  |
|---------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `static String resolve(String query)`                                           | Resolve marcadores simples `:name:`. Se a consulta contiver qualquer marcador `:name++:`, lança `IllegalArgumentException` com mensagem `No size provided for multi-value parameter: <name>`.                  |
| `static String resolve(String query, int multiValueSize)`                       | Resolve todo marcador `:name++:` na consulta usando a mesma contagem. Lança `IllegalArgumentException` com mensagem `Multi-value size must be non-negative: <size>` imediatamente quando `multiValueSize < 0`. |
| `static String resolve(String query, Map<String, IntSupplier> parameterCounts)` | Resolve marcadores simples e cada nome distinto de parâmetro multi-valor através de sua entrada `IntSupplier` no mapa.                                                                                         |

### Detalhes de `resolve(String query, Map<String, IntSupplier> parameterCounts)`

- `query` nulo ou `parameterCounts` nulo lança `NullPointerException` (parâmetros `query` e `parameterCounts`).
- Para cada nome distinto de `:name++:`, o mapa é consultado uma vez por chamada de `resolve`; a contagem resultante é colocada em cache e reutilizada para ocorrências repetidas desse nome na mesma consulta.
- Se o mapa não tiver entrada para um nome multi-valor, lança `IllegalArgumentException` com mensagem `No size provided for multi-value parameter: <name>`.
- Se um supplier retornar contagem negativa, lança `IllegalArgumentException` com mensagem `Multi-value size must be non-negative for parameter <name>: <count>`.
- O supplier de um nome só é invocado quando esse marcador `:name++:` ocorre na consulta.
- Uma entrada `IntSupplier` nula é tratada como ausente e produz o mesmo erro `No size provided...`.

## Exemplos

Marcadores simples:

```java
String sql = NamedParameterResolver.resolve(
        "SELECT id, name FROM categories WHERE id = :id: AND name = :name:"
);
// SELECT id, name FROM categories WHERE id = ? AND name = ?
```

Marcador multi-valor com tamanho fixo:

```java
String sql = NamedParameterResolver.resolve(
        "SELECT id FROM categories WHERE id IN :ids++: ORDER BY id",
        3
);
// SELECT id FROM categories WHERE id IN (?, ?, ?) ORDER BY id
```

Contagens por nome:

```java
Map<String, IntSupplier> counts = Map.of(
        "ids", () -> ids.size(),
        "priorities", () -> priorities.size()
);
String sql = NamedParameterResolver.resolve(
        "SELECT id FROM categories WHERE id IN :ids++: AND priority IN :priorities++:",
        counts
);
```

A sobrecarga de mapa resolve ambos os marcadores independentemente; cada supplier é chamado uma vez para seu nome distinto.

Tratamento de marcador inválido:

```java
// Lança IllegalArgumentException: No size provided for multi-value parameter: ids
NamedParameterResolver.resolve("SELECT id FROM categories WHERE id IN :ids++:");

// Lança IllegalArgumentException: Multi-value size must be non-negative: -1
NamedParameterResolver.resolve("SELECT id FROM categories WHERE id IN :ids++:", -1);

// Lança IllegalArgumentException: Multi-value size must be non-negative for parameter ids: -2
NamedParameterResolver.resolve("SELECT id IN :ids++:", Map.of("ids", () -> -2));

// Sem delimitador final válido: retorna o texto sem alteração
NamedParameterResolver.resolve("SELECT ':notAParam' AS text");
```

## Regras e limitações

- A resolução é reescrita pura de string e não interpreta SQL completo; marcadores dentro de literais de string ou comentários são substituídos da mesma forma que marcadores no código SQL. Evite texto semelhante a marcador em literais/comentários ou construa-o dinamicamente.
- O resolvedor nunca vincula valores. Você deve vincular um parâmetro por `?` gerado na ordem dos placeholders; use [`DynamicQuery`](dynamic-query.md) e um `StatementBinder` para vinculação pertencente ao consumidor.
- Nomes de parâmetros diferenciam maiúsculas de minúsculas e não são convertidos de camelCase para snake_case por este utilitário. Use o nome exato escrito no SQL.
- Mensagens de erro fazem parte do texto observado das exceções; corresponder ao sufixo com o nome do parâmetro é a abordagem mais estável se necessário.
- O utilitário é sem estado exceto pelo cache de contagens por chamada e é seguro chamá-lo independentemente; o cache dura apenas uma invocação de `resolve`.

## Relacionados

- [`DynamicQuery`](dynamic-query.md)
- [Fábrica de statement](statement-factory.md)
- [`@Query`](../annotations/query.md)
- [`@Command`](../annotations/command.md)

# Documentação JDBC++

[English](README.md) | Português - Brasil

Documentação da API pública exposta por `jdbc-plus-plus-api` e do comportamento implementado por `jdbc-plus-plus-processor`.

## Primeiros Passos

- [Primeiros Passos](../README.pt-BR.md)

## Anotações

- [`@DAO`](pt-BR/annotations/dao.md) — Declara interfaces ou classes abstratas cuja implementação DAO é gerada.
- [`@Query`](pt-BR/annotations/query.md) — Declara métodos de leitura e configura SQL, fábrica de statement e encapsulamento de exceções.
- [`@Command`](pt-BR/annotations/command.md) — Declara métodos de inserção, atualização e exclusão, incluindo retorno de chave gerada e linhas afetadas.
- [`@ResultBuildStrategy`](pt-BR/annotations/result-build-strategy.md) — Escolhe o mapeamento por construtor, setter, fábrica estática ou resultado simples e a implementação da coleção.
- [`@InputParam`](pt-BR/annotations/input-param.md) — Personaliza como parâmetros de método e propriedades de DTO mapeiam para parâmetros SQL.
- [`@PropStrategy`](pt-BR/annotations/prop-strategy.md) — Mapeia campos da classe de resultado, campos do builder e parâmetros de construtor/fábrica para colunas do result set e setters.
- [`@InputMap`](pt-BR/annotations/input-map.md) — Delega todo ou parte da vinculação de parâmetros do statement para métodos DAO personalizados.
- [`@ResultSetMap`](pt-BR/annotations/result-set-map.md) — Delega o mapeamento de `ResultSet` de chave gerada para um método DAO personalizado.
- [`@ColumnMapRange`](pt-BR/annotations/column-map-range.md) — Substitui um intervalo de posições de estratégia de mapeamento de resultado por um método personalizado.
- [`@FullColumnMap`](pt-BR/annotations/full-column-map.md) — Delega o mapeamento completo de uma linha de resultado para um método personalizado.

## Recursos

- [Fábrica de statement](pt-BR/features/statement-factory.md) — Constrói e vincula manualmente um `PreparedStatement` para `@Query` e `@Command`.
- [Consulta dinâmica](pt-BR/features/dynamic-query.md) — Compõe fragmentos SQL e callbacks de vinculação condicionalmente em tempo de build.
- [Resolvedor de parâmetros nomeados](pt-BR/features/named-parameter-resolver.md) — Converte marcadores `:name:` e `:name++:` em placeholders JDBC.
- [Conversão de tipos](pt-BR/features/type-conversion.md) — Valores de `JDBCITypeConverterEnum` e mapeamentos de tipos internos do processador.
- [Integração com Spring](pt-BR/features/spring-integration.md) — Uso do JDBC++ com Spring e integração dos DAOs gerados com `@Transactional`.

## Versões de idioma

Cada página possui uma contraparte em inglês em [`docs/en`](README.md). Os links relativos conectam páginas espelhadas e páginas relacionadas nos dois idiomas.

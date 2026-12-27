# Integração com Spring

[English](../../en/features/spring-integration.md) | Português - Brasil

[Índice da documentação](../../README.pt-BR.md) · [Primeiros Passos](../../../README.pt-BR.md)

## Usando JDBC++ com Spring sem configuração adicional

O JDBC++ não depende do Spring. Os DAOs gerados funcionam diretamente com a abstração padrão `javax.sql.DataSource`, obtendo conexões por meio de `DataSource.getConnection()` e fechando-as por meio de `Connection.close()`.

Em uma aplicação Spring Boot, nenhuma configuração específica do JDBC++ é necessária para usar os DAOs. A aplicação só precisa fornecer um bean `DataSource`, que normalmente é criado automaticamente pela auto-configuração do Spring Boot. Os consumidores podem registrar DAOs como beans Spring ou instanciá-los por outros meios, dependendo da arquitetura de sua aplicação.

## Integração com `@Transactional`

Embora os DAOs funcionem normalmente quando recebem um `DataSource`, a integração com o gerenciamento de transações do Spring requer configuração adicional.

Os DAOs gerados obtêm e liberam conexões diretamente por meio de `DataSource.getConnection()` e `Connection.close()`. Para garantir que essas operações participem de transações gerenciadas pelo Spring, `TransactionAwareDataSourceProxy` deve ser usado ao fornecer o `DataSource` ao DAO.

```java
@Configuration(proxyBeanMethods = false)
class JDBCPPConfig {

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new JdbcTransactionManager(dataSource);
    }

    @Bean
    public CategoryDAO categoryDAO(DataSource dataSource) {
        var transactionAwareDataSource =
                new TransactionAwareDataSourceProxy(dataSource);

        return new CategoryDAOImpl(transactionAwareDataSource);
    }

}
```

Detalhes importantes:

- `JdbcTransactionManager` usa o `DataSource` original para gerenciar transações.
- `TransactionAwareDataSourceProxy` permite que conexões obtidas pelo DAO participem de uma transação ativa gerenciada pelo Spring.
- O proxy é usado apenas ao criar o DAO; ele não deve substituir o `DataSource` original usado pelo gerenciador de transações.
- `CategoryDAOImpl` representa a implementação gerada pelo processador de anotações. Seu nome é fornecido como exemplo.

### Usando `@Transactional` em um serviço

Depois que o DAO é criado com o `DataSource` com proxy, várias operações do DAO podem participar da mesma transação quando chamadas de um método de serviço transacional:

```java
@Service
class CategoryService {

    private final CategoryDAO categoryDAO;

    CategoryService(CategoryDAO categoryDAO) {
        this.categoryDAO = categoryDAO;
    }

    @Transactional
    public void createCategoryAndAudit(final Category category) throws SQLException {
        categoryDAO.insert(category);
        categoryDAO.insertAudit(category);
    }

}
```

Por padrão, o Spring faz rollback de transações para `RuntimeException` e `Error`. Para exceções verificadas, como `SQLException`, uma regra explícita de rollback deve ser configurada:

```java
@Transactional(rollbackFor = SQLException.class)
public void createCategoryAndAudit(final Category category) throws SQLException {
    categoryDAO.insert(category);
    categoryDAO.insertAudit(category);
}
```

Apenas registrar um DAO como bean Spring não faz com que `@Transactional` participe do tratamento de conexões do DAO; a configuração com `TransactionAwareDataSourceProxy` é necessária.

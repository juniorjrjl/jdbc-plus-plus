package br.com.jdbcpp.processor.service.dao.statement;

import com.palantir.javapoet.MethodSpec;

public class UnparameterizedStatement {

    public void build(final MethodSpec.Builder methodBuilder,
                      final String statement,
                      final String connectionVar,
                      final String connectionCall,
                      final String statementVar,
                      final String resultSetVar,
                      final boolean readMethod) {
        StatementSqlEmitter.emitStatementVariable(
                methodBuilder,
                statement,
                StatementBuilder.STATEMENT_COMMAND_VAR
        );

        if (readMethod) {
            final var tryExecuteStatementVar = """
                        try(final var $N = $N;
                        final var $N = $N.createStatement();
                        final var $N = $N.executeQuery(statement))
                        """;
            methodBuilder.beginControlFlow(
                    tryExecuteStatementVar,
                    connectionVar,
                    connectionCall,
                    statementVar,
                    connectionVar,
                    resultSetVar,
                    statementVar
            );
            return;
        }
        final var tryExecuteStatementVar = """
                        try(final var $N = $N;
                        final var $N = $N.createStatement())
                        """;
        methodBuilder.beginControlFlow(
                tryExecuteStatementVar,
                connectionVar,
                connectionCall,
                statementVar,
                connectionVar
        );
    }

}

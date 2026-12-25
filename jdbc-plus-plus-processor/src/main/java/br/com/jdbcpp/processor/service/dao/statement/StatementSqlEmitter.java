package br.com.jdbcpp.processor.service.dao.statement;

import com.palantir.javapoet.MethodSpec;

final class StatementSqlEmitter {

    private StatementSqlEmitter() {
    }

    static void emitStatementVariable(final MethodSpec.Builder methodBuilder,
                                      final String statement,
                                      final String statementCommandVar) {
        if (statement.contains("\n")) {
            methodBuilder.addStatement(
                    "final var $N = $L",
                    statementCommandVar,
                    "\"\"\"\n" + statement + "\"\"\""
            );
        } else {
            methodBuilder.addStatement(
                    "final var $N = $S",
                    statementCommandVar,
                    statement
            );
        }
    }

}

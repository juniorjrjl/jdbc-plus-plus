package br.com.jdbcpp.processor.service.dao.statement;

import br.com.jdbcpp.processor.dto.statement.StatementInfo;
import br.com.jdbcpp.processor.service.dao.statement.param.StatementParamResolver;
import com.palantir.javapoet.CodeBlock;
import com.palantir.javapoet.MethodSpec;

import java.util.List;

public class PrepareStatement {

    public void build(final MethodSpec.Builder methodBuilder,
                      final StatementInfo statementInfo,
                      final StatementParamResolver statementResolver,
                      final String connectionVar,
                      final String connectionCall,
                      final String statementVar,
                      final List<String> dataNameOrIndex) {
        emitStatementVariable(methodBuilder, statementInfo, statementResolver);
        emitStatementResources(
                methodBuilder,
                connectionVar,
                connectionCall,
                statementVar,
                dataNameOrIndex
        );
    }

    private void emitStatementVariable(final MethodSpec.Builder methodBuilder,
                                       final StatementInfo statementInfo,
                                       final StatementParamResolver statementResolver) {
        if (statementInfo.sqlNotSplit()) {
            StatementSqlEmitter.emitStatementVariable(
                    methodBuilder,
                    statementInfo.getNoSplitFullSQL(),
                    StatementBuilder.STATEMENT_COMMAND_VAR
            );
            return;
        }

        statementResolver.buildCollectionSizes(methodBuilder, statementInfo.sql());
        methodBuilder.addStatement("final var $N = preStatement.toString()", StatementBuilder.STATEMENT_COMMAND_VAR);
    }

    private void emitStatementResources(final MethodSpec.Builder methodBuilder,
                                        final String connectionVar,
                                        final String connectionCall,
                                        final String statementVar,
                                        final List<String> dataNameOrIndex) {
        if (dataNameOrIndex.isEmpty()) {
            methodBuilder.beginControlFlow("""
                    try (final var $N = $N;
                    final var $N = $N.prepareStatement($N))
                    """,
                    connectionVar,
                    connectionCall,
                    statementVar,
                    connectionVar,
                    StatementBuilder.STATEMENT_COMMAND_VAR
            );
            return;
        }

        final var numericKeys = dataNameOrIndex.stream()
                .allMatch(d -> d.chars().allMatch(Character::isDigit));
        final var keys = dataNameOrIndex.stream()
                .map(d -> numericKeys ? CodeBlock.of("$L", d) : CodeBlock.of("$S", d))
                .collect(CodeBlock.joining(", "));
        final var tryPrepareStmt = numericKeys ?
                """
                try (final var $N = $N;
                final var $N = $N.prepareStatement($N, new int[] { $L }))
                """ :
                """
                try (final var $N = $N;
                final var $N = $N.prepareStatement($N, new String[] { $L }))
                """;
        methodBuilder.beginControlFlow(tryPrepareStmt,
                connectionVar,
                connectionCall,
                statementVar,
                connectionVar,
                StatementBuilder.STATEMENT_COMMAND_VAR,
                keys
        );
    }

}

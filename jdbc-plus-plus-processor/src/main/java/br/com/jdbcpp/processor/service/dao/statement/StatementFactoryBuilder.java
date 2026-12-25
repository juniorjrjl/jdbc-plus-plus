package br.com.jdbcpp.processor.service.dao.statement;

import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import com.palantir.javapoet.MethodSpec;

import java.util.ArrayList;

import static java.util.Objects.requireNonNull;

public class StatementFactoryBuilder {

    public void build(final MethodSpec.Builder methodBuilder,
                      final MethodInfo methodInfo,
                      final String connectionVar,
                      final String connectionCall,
                      final String statementVar) {
        final var statementFactory = requireNonNull(
                methodInfo.getStatementFactory(),
                "statementFactory is required"
        );
        final var arguments = new ArrayList<String>();
        methodInfo.getParams().stream()
                .map(ParamInfo::getName)
                .forEach(arguments::add);
        arguments.add(connectionVar);

        methodBuilder.beginControlFlow(
                """
                try (final var $N = $N;
                final var $N = $N($L))
                """,
                connectionVar,
                connectionCall,
                statementVar,
                statementFactory,
                String.join(", ", arguments)
        );
        methodBuilder.beginControlFlow("if ($N == null)", statementVar)
                .addStatement(
                        "throw new $T($S)",
                        NullPointerException.class,
                        "Statement factory " + statementFactory + " returned null"
                )
                .endControlFlow();
    }

}

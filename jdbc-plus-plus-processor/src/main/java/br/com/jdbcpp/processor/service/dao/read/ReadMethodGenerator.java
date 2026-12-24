package br.com.jdbcpp.processor.service.dao.read;

import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.service.dao.AbstractMethodGenerator;
import br.com.jdbcpp.processor.service.dao.statement.StatementBuilder;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;

import javax.lang.model.type.TypeMirror;
import java.util.Collections;

public abstract class ReadMethodGenerator<T extends MethodInfo> extends AbstractMethodGenerator<T> {

    protected ReadMethodGenerator(final StatementBuilder statementBuilder,
                                  final TypeMirror sqlException) {
        super(statementBuilder, sqlException);
    }

    @Override
    public final MethodSpec.Builder build(final T methodInfo,
                                          final String connectionCall) {
        final var receivedException = TypeName.get(methodInfo.getPackException());
        final var methodBuilder = buildMethodSignature(methodInfo, receivedException);

        buildStatement(methodBuilder, methodInfo, connectionCall, Collections.emptyList());

        final var needsResultSetResource = methodInfo.hasStatementFactory() ||
                !methodInfo.unParameterizedStatement();
        if (needsResultSetResource) {
            methodBuilder.beginControlFlow(
                    "try (final var $N = $N.executeQuery())",
                    RESULT_SET_VAR,
                    STATEMENT_VAR
            );
        }

        buildResult(methodInfo, methodBuilder);

        if (needsResultSetResource) {
            methodBuilder.endControlFlow();
        }

        return appendCatch(methodBuilder, receivedException);
    }

    protected abstract void buildResult(T methodInfo, MethodSpec.Builder methodBuilder);

}

package br.com.jdbcpp.processor.service.dao.write;

import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.service.dao.AbstractMethodGenerator;
import br.com.jdbcpp.processor.service.dao.statement.StatementBuilder;
import br.com.jdbcpp.processor.util.JDBCUtil;
import com.palantir.javapoet.ClassName;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;
import org.jspecify.annotations.Nullable;

import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

public abstract class WriteMethodGenerator<T extends MethodInfo> extends AbstractMethodGenerator<T> {

    protected WriteMethodGenerator(final StatementBuilder statementBuilder,
                                   final TypeMirror sqlException){
        super(statementBuilder, sqlException);
    }

    @Override
    public final MethodSpec.Builder build(final T methodInfo,
                                          final String connectionCall) {
        final var receivedException = TypeName.get(methodInfo.getPackException());
        final var methodBuilder = buildMethodSignature(methodInfo, receivedException);

        buildStatement(methodBuilder, methodInfo, connectionCall, returnedKeys(methodInfo));

        final var statementCommandVar = statementBuilder.getStatementCommandVar();
        final var executeCall = methodInfo.hasStatementFactory() ||
                !methodInfo.unParameterizedStatement()
                ? "$N.executeUpdate()"
                : "$N.executeUpdate(" + statementCommandVar + ")";

        if (isReturnRowsAffected(methodInfo)) {
            buildReturnRowsAffected(methodInfo, methodBuilder, executeCall);
        } else if (methodInfo.getReturnType().getKind() == TypeKind.VOID) {
            methodBuilder.addStatement(executeCall, STATEMENT_VAR);
        } else {
            buildReturnPK(methodInfo, methodBuilder, executeCall, customReturnType(methodInfo));
        }

        return appendCatch(methodBuilder, receivedException);
    }

    protected List<String> returnedKeys(final T methodInfo) {
        return Collections.emptyList();
    }

    protected abstract boolean isReturnRowsAffected(T methodInfo);

    @Nullable
    protected abstract String customReturnType(T methodInfo);

    protected void buildReturnPK(final T methodInfo,
                                 final MethodSpec.Builder methodBuilder,
                                 final String executeCall,
                                 @Nullable
                                 final String customReturnType) {
        final var generatedPK = "generatedPK";
        final var generatedKeys = "generatedKeys";
        final var returnType = TypeName.get(methodInfo.getReturnType());
        final var customReturnTypeName = Optional.ofNullable(customReturnType)
                .map(ClassName::bestGuess)
                .orElse(null);
        methodBuilder.addStatement(executeCall, STATEMENT_VAR);
        methodBuilder.beginControlFlow("try (final var $N = $N.getGeneratedKeys())", generatedKeys, STATEMENT_VAR);
        methodBuilder.beginControlFlow("if ($N.next())", generatedKeys);

        final var operationCustomize = methodInfo.getOperationCustomize();
        if (nonNull(operationCustomize) && nonNull(operationCustomize.fullColumnMap())) {
            methodBuilder.addStatement("return $N($N)", operationCustomize.fullColumnMap(), generatedKeys);
        } else if (nonNull(operationCustomize) && nonNull(operationCustomize.resultSetMap())) {
            methodBuilder.addStatement("return $N($N, $L)", operationCustomize.resultSetMap(), generatedKeys, 1);
        } else {
            JDBCUtil.getResultSetGetter(
                    isNull(customReturnTypeName) ? returnType : customReturnTypeName,
                    "1",
                    generatedKeys,
                    generatedPK,
                    false,
                    methodBuilder
            );
            methodBuilder.addStatement("return $N", generatedPK);
        }


        methodBuilder.nextControlFlow("else");
        methodBuilder.addStatement("throw new $T($S)", IllegalStateException.class, "Generated keys not found");
        methodBuilder.endControlFlow();
        methodBuilder.endControlFlow();
    }

    protected void buildReturnRowsAffected(final T methodInfo,
                                           final MethodSpec.Builder methodBuilder,
                                           final String executeCall) {
        if (TypeName.get(methodInfo.getReturnType()).isBoxedPrimitive() &&
                TypeName.get(methodInfo.getReturnType()).equals(ClassName.get(Long.class))) {
            methodBuilder.addStatement(
                    "return $T.valueOf(" + executeCall + ")",
                    Long.class,
                    STATEMENT_VAR
            );
        } else {
            methodBuilder.addStatement("return " + executeCall, STATEMENT_VAR);
        }
    }
}

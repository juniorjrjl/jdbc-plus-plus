package br.com.jdbcpp.processor.service.dao.read.select;

import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectNullableMethodInfo;
import br.com.jdbcpp.processor.service.dao.read.ReadMethodGenerator;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultSetDelegator;
import br.com.jdbcpp.processor.service.dao.statement.StatementBuilder;
import com.palantir.javapoet.MethodSpec;

import javax.lang.model.type.TypeMirror;

public class SelectSingleMethodGenerator extends ReadMethodGenerator<SelectNullableMethodInfo> {

    protected final SelectResultSetDelegator selectResultSetDelegator;

    public SelectSingleMethodGenerator(final SelectResultSetDelegator selectResultSetDelegator,
                                       final StatementBuilder statementBuilder,
                                       final TypeMirror sqlException) {
        super(statementBuilder, sqlException);
        this.selectResultSetDelegator = selectResultSetDelegator;
    }

    @Override
    public boolean useInstance(final MethodInfo methodInfo) {
        return methodInfo instanceof SelectNullableMethodInfo;
    }

    @Override
    protected void buildResult(final SelectNullableMethodInfo methodInfo,
                               final MethodSpec.Builder methodBuilder) {
        methodBuilder.beginControlFlow("if ($N.next())", RESULT_SET_VAR);

        selectResultSetDelegator.build(
                methodInfo,
                MODEL_VAR,
                RESULT_SET_VAR,
                methodBuilder
        );

        methodBuilder.addStatement("return model")
                .nextControlFlow("else");
        if (methodInfo.getReturnType().getKind().isPrimitive()) {
            methodBuilder.addStatement("return $L", primitiveDefault(methodInfo));
        } else {
            methodBuilder.addStatement("return null");
        }
        methodBuilder.endControlFlow();
    }

    private static String primitiveDefault(final SelectNullableMethodInfo methodInfo) {
        return switch (methodInfo.getReturnType().getKind()) {
            case BOOLEAN -> "false";
            case CHAR -> "'\\0'";
            case LONG -> "0L";
            case FLOAT -> "0.0f";
            case DOUBLE -> "0.0d";
            default -> "0";
        };
    }

}

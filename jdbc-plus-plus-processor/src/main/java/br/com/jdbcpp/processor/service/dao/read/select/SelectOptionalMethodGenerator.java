package br.com.jdbcpp.processor.service.dao.read.select;

import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectOptionalMethodInfo;
import br.com.jdbcpp.processor.service.dao.read.ReadMethodGenerator;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultSetDelegator;
import br.com.jdbcpp.processor.service.dao.statement.StatementBuilder;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;

import javax.lang.model.type.TypeMirror;
import java.util.Optional;

public class SelectOptionalMethodGenerator extends ReadMethodGenerator<SelectOptionalMethodInfo> {

    protected final SelectResultSetDelegator selectResultSetDelegator;

    public SelectOptionalMethodGenerator(final SelectResultSetDelegator selectResultSetDelegator,
                                         final StatementBuilder statementBuilder,
                                         final TypeMirror sqlException) {
        super(statementBuilder, sqlException);
        this.selectResultSetDelegator = selectResultSetDelegator;
    }

    @Override
    public boolean useInstance(final MethodInfo methodInfo) {
        return methodInfo instanceof SelectOptionalMethodInfo;
    }

    @Override
    protected TypeName returnType(final SelectOptionalMethodInfo methodInfo) {
        return TypeName.get(methodInfo.getContainerReturnTypeMirror());
    }

    @Override
    protected void buildResult(final SelectOptionalMethodInfo methodInfo,
                               final MethodSpec.Builder methodBuilder) {
        methodBuilder.beginControlFlow("if ($N.next())", RESULT_SET_VAR);

        selectResultSetDelegator.build(
                methodInfo,
                MODEL_VAR,
                RESULT_SET_VAR,
                methodBuilder
        );

        methodBuilder.addStatement("return $T.of(model)", Optional.class)
                .nextControlFlow("else")
                .addStatement("return $T.empty()", Optional.class)
                .endControlFlow();
    }

}

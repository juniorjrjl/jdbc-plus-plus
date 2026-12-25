package br.com.jdbcpp.processor.service.dao.write.update;

import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.UpdateMethod;
import br.com.jdbcpp.processor.service.dao.statement.StatementBuilder;
import br.com.jdbcpp.processor.service.dao.write.WriteMethodGenerator;
import org.jspecify.annotations.Nullable;

import javax.lang.model.type.TypeMirror;

public class UpdateMethodGenerator extends WriteMethodGenerator<UpdateMethod> {

    public UpdateMethodGenerator(final StatementBuilder statementBuilder,
                                 final TypeMirror sqlException){
        super(statementBuilder, sqlException);
    }

    @Override
    public boolean useInstance(final MethodInfo methodInfo) {
        return methodInfo instanceof UpdateMethod;
    }

    @Override
    protected boolean isReturnRowsAffected(final UpdateMethod methodInfo) {
        return methodInfo.isReturnRowsAffected();
    }

    @Nullable
    @Override
    protected String customReturnType(final UpdateMethod methodInfo) {
        return methodInfo.getCustomReturnType();
    }
}

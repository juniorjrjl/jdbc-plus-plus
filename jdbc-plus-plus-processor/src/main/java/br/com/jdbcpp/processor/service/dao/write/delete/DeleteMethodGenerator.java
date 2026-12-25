package br.com.jdbcpp.processor.service.dao.write.delete;

import br.com.jdbcpp.processor.dto.method.DeleteMethod;
import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.service.dao.statement.StatementBuilder;
import br.com.jdbcpp.processor.service.dao.write.WriteMethodGenerator;
import org.jspecify.annotations.Nullable;

import javax.lang.model.type.TypeMirror;

public class DeleteMethodGenerator extends WriteMethodGenerator<DeleteMethod> {

    public DeleteMethodGenerator(final StatementBuilder statementBuilder,
                                 final TypeMirror sqlException){
        super(statementBuilder, sqlException);
    }

    @Override
    public boolean useInstance(final MethodInfo methodInfo) {
        return methodInfo instanceof DeleteMethod;
    }

    @Override
    protected boolean isReturnRowsAffected(final DeleteMethod methodInfo) {
        return methodInfo.isReturnRowsAffected();
    }

    @Nullable
    @Override
    protected String customReturnType(final DeleteMethod methodInfo) {
        return methodInfo.getCustomReturnType();
    }

}

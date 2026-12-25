package br.com.jdbcpp.processor.service.dao.write.insert;

import br.com.jdbcpp.processor.dto.method.InsertMethod;
import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.service.dao.statement.StatementBuilder;
import br.com.jdbcpp.processor.service.dao.write.WriteMethodGenerator;
import org.jspecify.annotations.Nullable;

import javax.lang.model.type.TypeMirror;
import java.util.List;

public class InsertMethodGenerator extends WriteMethodGenerator<InsertMethod> {

    public InsertMethodGenerator(final StatementBuilder statementBuilder,
                                 final TypeMirror sqlException){
        super(statementBuilder, sqlException);
    }

    @Override
    public boolean useInstance(final MethodInfo methodInfo) {
        return methodInfo instanceof InsertMethod;
    }

    @Override
    protected List<String> returnedKeys(final InsertMethod methodInfo) {
        return methodInfo.getDataNameOrIndex();
    }

    @Override
    protected boolean isReturnRowsAffected(final InsertMethod methodInfo) {
        return methodInfo.isReturnRowsAffected();
    }

    @Nullable
    @Override
    protected String customReturnType(final InsertMethod methodInfo) {
        return methodInfo.getCustomReturnType();
    }

}

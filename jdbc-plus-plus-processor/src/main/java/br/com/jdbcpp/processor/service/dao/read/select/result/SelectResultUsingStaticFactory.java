package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.result.ConstructorStrategy;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;
import org.jspecify.annotations.Nullable;

import javax.lang.model.type.TypeMirror;
import java.util.List;

public class SelectResultUsingStaticFactory {

    public void build(final List<ConstructorStrategy> strategies,
                      final String factoryMethodName,
                      final String objectResultName,
                      final TypeMirror returnType,
                      final String resultSetVar,
                      final MethodSpec.Builder builder,
                      @Nullable
                      final OperationCustomize operationCustomize) {
        final var rsVarNames = PositionalResultMapping.map(
                strategies,
                resultSetVar,
                builder,
                operationCustomize
        );
        final var statement = "final var $L = $T.$N("
                + PositionalResultMapping.placeholders(rsVarNames.size())
                + ")";
        final var params = new Object[rsVarNames.size() + 3];
        params[0] = objectResultName;
        params[1] = TypeName.get(returnType);
        params[2] = factoryMethodName;
        System.arraycopy(rsVarNames.toArray(), 0, params, 3, rsVarNames.size());
        builder.addStatement(statement, params);
    }

}

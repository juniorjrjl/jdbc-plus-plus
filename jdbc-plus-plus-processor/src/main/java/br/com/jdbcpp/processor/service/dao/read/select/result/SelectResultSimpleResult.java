package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.result.SimpleResultStrategy;
import br.com.jdbcpp.processor.util.JDBCUtil;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;

import java.util.List;

public class SelectResultSimpleResult {

    public void build(final List<SimpleResultStrategy> strategies,
                      final String objectResultName,
                      final String resultSetVar,
                      final MethodSpec.Builder builder) {
        final var strategy = strategies.getFirst();
        JDBCUtil.getResultSetGetter(
                TypeName.get(strategy.getType()),
                ResultColumnAccessor.columnAccessor(strategy),
                resultSetVar,
                objectResultName,
                false,
                builder);
    }
}

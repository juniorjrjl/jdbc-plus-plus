package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.result.SelectReturnStrategy;
import br.com.jdbcpp.processor.util.StringUtil;

import static java.util.Objects.nonNull;

final class ResultColumnAccessor {

    private ResultColumnAccessor() {
    }

    static String columnAccessor(final SelectReturnStrategy<?> strategy) {
        final var resultSetIndex = strategy.getResultSetIndex();
        if (nonNull(resultSetIndex)) {
            return String.valueOf(resultSetIndex);
        }

        final var columnName = StringUtil.camelToSnakeCase(strategy.getName());
        return StringUtil.toQuotedString(columnName);
    }

}

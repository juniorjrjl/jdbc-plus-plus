package br.com.jdbcpp.processor.service.dao.statement;

import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectCollectionMethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectNullableMethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectOptionalMethodInfo;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.service.dao.statement.param.ClassParamResolver;
import br.com.jdbcpp.processor.service.dao.statement.param.SimpleParamResolver;
import br.com.jdbcpp.processor.service.dao.statement.param.StatementParamResolver;
import com.palantir.javapoet.MethodSpec;

import java.util.List;

import static java.util.Objects.requireNonNull;

public class StatementBuilder {

    static final String STATEMENT_COMMAND_VAR = "statement";

    private final UnparameterizedStatement unparameterizedStatement;
    private final PrepareStatement prepareStatement;
    private final StatementInputBuilder statementInputBuilder;
    private final StatementFactoryBuilder statementFactoryBuilder;

    public StatementBuilder(final UnparameterizedStatement unparameterizedStatement,
                            final PrepareStatement prepareStatement) {
        this.unparameterizedStatement = unparameterizedStatement;
        this.prepareStatement = prepareStatement;
        this.statementInputBuilder = new StatementInputBuilder();
        this.statementFactoryBuilder = new StatementFactoryBuilder();
    }

    public String getStatementCommandVar() {
        return STATEMENT_COMMAND_VAR;
    }

    public void build(final MethodSpec.Builder methodBuilder,
                      final MethodInfo methodInfo,
                      final String connectionVar,
                      final String connectionCall,
                      final String statementVar,
                      final String resultSetVar,
                      final List<String> dataNameOrIndex) {
        if (methodInfo.hasStatementFactory()) {
            statementFactoryBuilder.build(
                    methodBuilder,
                    methodInfo,
                    connectionVar,
                    connectionCall,
                    statementVar
            );
            return;
        }

        final var statement = requireNonNull(
                methodInfo.getStatement(),
                "statement is required when statementFactory is not configured"
        );
        final var readMethod = methodInfo instanceof SelectNullableMethodInfo ||
                methodInfo instanceof SelectCollectionMethodInfo ||
                methodInfo instanceof SelectOptionalMethodInfo;
        if (methodInfo.unParameterizedStatement()) {
            unparameterizedStatement.build(
                    methodBuilder,
                    statement.getNoSplitFullSQL(),
                    connectionVar,
                    connectionCall,
                    statementVar,
                    resultSetVar,
                    readMethod
            );
            return;
        }

        final var statementResolver = createStatementResolver(methodInfo);
        prepareStatement.build(
                methodBuilder,
                statement,
                statementResolver,
                connectionVar,
                connectionCall,
                statementVar,
                dataNameOrIndex
        );
        statementInputBuilder.build(
                methodBuilder,
                methodInfo.getParams(),
                methodInfo.getOperationCustomize(),
                statement,
                statementResolver,
                statementVar
        );
    }

    private static StatementParamResolver createStatementResolver(final MethodInfo methodInfo) {
        if (!methodInfo.useClassParam()) {
            return new SimpleParamResolver(
                    methodInfo.getName(),
                    methodInfo.getSimpleParams(),
                    methodInfo.getParams().stream()
                            .filter(ParamInfo::hasContainer)
                            .toList()
            );
        }

        final var classPropertyMap = methodInfo.getClassPropertyMap();
        return new ClassParamResolver(
                methodInfo.getName(),
                classPropertyMap,
                classPropertyMap.values().stream()
                        .map(List::getLast)
                        .filter(ParamInfo::hasContainer)
                        .toList()
        );
    }

}

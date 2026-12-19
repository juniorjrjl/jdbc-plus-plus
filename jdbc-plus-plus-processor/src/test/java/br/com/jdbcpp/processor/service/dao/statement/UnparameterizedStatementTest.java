package br.com.jdbcpp.processor.service.dao.statement;

import com.palantir.javapoet.MethodSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import util.extension.Fixture;
import util.extension.MicroProcessorExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/statement/UnparameterizedStatementTest.txt",
        packageName = "com.example"
)
class UnparameterizedStatementTest {

    @Test
    void shouldBuildReadStatementWithResultSet() {
        final var methodBuilder = methodBuilder();

        new UnparameterizedStatement().build(
                methodBuilder,
                "SELECT id FROM users",
                "connection",
                "dataSource.getConnection()",
                "statementObj",
                "resultSet",
                true
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var statement = "SELECT id FROM users";
                  try(final var connection = dataSource.getConnection();
                  final var statementObj = connection.createStatement();
                  final var resultSet = statementObj.executeQuery(statement))
                   {
                  }
                }
                """);
    }

    @Test
    void shouldBuildWriteStatementWithoutResultSet() {
        final var methodBuilder = methodBuilder();

        new UnparameterizedStatement().build(
                methodBuilder,
                "DELETE FROM users",
                "conn",
                "dataSource.getConnection()",
                "stmt",
                "rs",
                false
        );
        methodBuilder.endControlFlow();

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var statement = "DELETE FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement())
                   {
                  }
                }
                """);
    }

    private static MethodSpec.Builder methodBuilder() {
        return MethodSpec.methodBuilder("test").returns(void.class);
    }

}

package br.com.jdbcpp.processor.service.dao.statement;

import com.palantir.javapoet.MethodSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import util.extension.Fixture;
import util.extension.MicroProcessorExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/statement/StatementSqlEmitterTest.txt",
        packageName = "com.example"
)
class StatementSqlEmitterTest {

    @Test
    void shouldEmitSingleLineStatement() {
        final var methodBuilder = methodBuilder();

        StatementSqlEmitter.emitStatementVariable(
                methodBuilder,
                "DELETE FROM users WHERE name = 'test'",
                "sql"
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var sql = "DELETE FROM users WHERE name = 'test'";
                }
                """);
    }

    @Test
    void shouldEmitMultilineStatementAsTextBlock() {
        final var methodBuilder = methodBuilder();

        StatementSqlEmitter.emitStatementVariable(
                methodBuilder,
                "INSERT INTO users (name)\nVALUES ('test')",
                "statement"
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  final var statement = \"\"\"
                      INSERT INTO users (name)
                      VALUES ('test')\"\"\";
                }
                """);
    }

    private static MethodSpec.Builder methodBuilder() {
        return MethodSpec.methodBuilder("test").returns(void.class);
    }

}

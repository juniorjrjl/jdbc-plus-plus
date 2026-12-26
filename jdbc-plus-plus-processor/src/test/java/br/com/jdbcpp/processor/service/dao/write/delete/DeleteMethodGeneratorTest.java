package br.com.jdbcpp.processor.service.dao.write.delete;

import br.com.jdbcpp.api.method.write.CommandType;
import br.com.jdbcpp.processor.dto.method.DeleteMethod;
import br.com.jdbcpp.processor.dto.method.InsertMethod;
import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.UpdateMethod;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import br.com.jdbcpp.processor.dto.statement.StatementInfo;
import br.com.jdbcpp.processor.dto.statement.StatementParam;
import br.com.jdbcpp.processor.service.dao.statement.PrepareStatement;
import br.com.jdbcpp.processor.service.dao.statement.StatementBuilder;
import br.com.jdbcpp.processor.service.dao.statement.UnparameterizedStatement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import util.extension.Fixture;
import util.extension.FixtureElement;
import util.extension.MicroProcessorExtension;
import util.extension.ProcessingEnv;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/write/delete/DeleteMethodGeneratorTest.txt",
        packageName = "com.example"
)
class DeleteMethodGeneratorTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;
    @FixtureElement
    private TypeElement fixture;

    @Test
    void shouldUseInstanceOnlyForDeleteMethod() {
        final var sqlException = type(SQLException.class);
        final var generator = createGenerator();

        assertThat(generator.useInstance(createDeleteMethod(
                "deleteUser",
                explicitVoidType(),
                List.of(),
                statement("DELETE FROM users", List.of()),
                sqlException,
                false,
                null
        ))).isTrue();
        assertThat(generator.useInstance(createInsertMethod(sqlException))).isFalse();
        assertThat(generator.useInstance(createUpdateMethod(sqlException))).isFalse();
    }

    @Test
    void shouldGenerateVoidDeleteMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("deleteUser");
        final var methodInfo = createDeleteMethod(
                "deleteUser",
                fixtureMethod.getReturnType(),
                List.of(),
                statement("DELETE FROM users", List.of()),
                sqlException,
                false,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public void deleteUser() throws java.sql.SQLException {
                  final var statement = "DELETE FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement())
                   {
                    stmt.executeUpdate(statement);
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateRowsAffectedDeleteMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("deleteUserRowsAffected");
        final var methodInfo = createDeleteMethod(
                "deleteUserRowsAffected",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("id", fixtureMethod.getParameters().getFirst().asType())),
                statement(
                        "DELETE FROM users WHERE id = ?",
                        List.of(StatementParam.simple("id"))
                ),
                sqlException,
                true,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public int deleteUserRowsAffected(final long id) throws java.sql.SQLException {
                  final var statement = "DELETE FROM users WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setLong(paramIndex++, id);
                    return stmt.executeUpdate();
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldUseCustomReturnTypeForGeneratedKey() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("deleteUserReturningKey");
        final var methodInfo = createDeleteMethod(
                "deleteUserReturningKey",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("id", fixtureMethod.getParameters().getFirst().asType())),
                statement(
                        "DELETE FROM users WHERE id = ?",
                        List.of(StatementParam.simple("id"))
                ),
                sqlException,
                false,
                "java.lang.String"
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.lang.Object deleteUserReturningKey(final long id) throws java.sql.SQLException {
                  final var statement = "DELETE FROM users WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setLong(paramIndex++, id);
                    stmt.executeUpdate();
                    try (final var generatedKeys = stmt.getGeneratedKeys()) {
                      if (generatedKeys.next()) {
                        final var generatedPK = generatedKeys.getString(1);
                        return generatedPK;
                      } else {
                        throw new java.lang.IllegalStateException("Generated keys not found");
                      }
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateReturningGeneratedKeyDeleteMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("deleteUserGeneratedKey");
        final var methodInfo = createDeleteMethod(
                "deleteUserGeneratedKey",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("id", fixtureMethod.getParameters().getFirst().asType())),
                statement(
                        "DELETE FROM users WHERE id = ?",
                        List.of(StatementParam.simple("id"))
                ),
                sqlException,
                false,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public long deleteUserGeneratedKey(final long id) throws java.sql.SQLException {
                  final var statement = "DELETE FROM users WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setLong(paramIndex++, id);
                    stmt.executeUpdate();
                    try (final var generatedKeys = stmt.getGeneratedKeys()) {
                      if (generatedKeys.next()) {
                        final var generatedPK = generatedKeys.getLong(1);
                        return generatedPK;
                      } else {
                        throw new java.lang.IllegalStateException("Generated keys not found");
                      }
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateBoxedLongRowsAffectedDeleteMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("deleteUserRowsAffectedBoxed");
        final var methodInfo = createDeleteMethod(
                "deleteUserRowsAffectedBoxed",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("id", fixtureMethod.getParameters().getFirst().asType())),
                statement(
                        "DELETE FROM users WHERE id = ?",
                        List.of(StatementParam.simple("id"))
                ),
                sqlException,
                true,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.lang.Long deleteUserRowsAffectedBoxed(final long id) throws java.sql.SQLException {
                  final var statement = "DELETE FROM users WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setLong(paramIndex++, id);
                    return java.lang.Long.valueOf(stmt.executeUpdate());
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldUseResultSetMapForGeneratedKey() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("deleteUserWithResultSetMap");
        final var operationCustomize = new OperationCustomize(null, "toUUID", null, List.of(), List.of());
        final var methodInfo = createDeleteMethod(
                "deleteUserWithResultSetMap",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("id", fixtureMethod.getParameters().getFirst().asType())),
                statement(
                        "DELETE FROM users WHERE id = ?",
                        List.of(StatementParam.simple("id"))
                ),
                sqlException,
                false,
                null,
                operationCustomize
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.lang.Object deleteUserWithResultSetMap(final long id) throws java.sql.SQLException {
                  final var statement = "DELETE FROM users WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setLong(paramIndex++, id);
                    stmt.executeUpdate();
                    try (final var generatedKeys = stmt.getGeneratedKeys()) {
                      if (generatedKeys.next()) {
                        return toUUID(generatedKeys, 1);
                      } else {
                        throw new java.lang.IllegalStateException("Generated keys not found");
                      }
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldWrapSqlExceptionWithCustomException() {
        final var customException = type("com.example.DeleteMethodGeneratorTest.CustomException");
        final var fixtureMethod = getMethod("deleteUserWithCustomException");
        final var methodInfo = createDeleteMethod(
                "deleteUserWithCustomException",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("id", fixtureMethod.getParameters().getFirst().asType())),
                statement(
                        "DELETE FROM users WHERE id = ?",
                        List.of(StatementParam.simple("id"))
                ),
                customException,
                false,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public void deleteUserWithCustomException(final long id) {
                  final var statement = "DELETE FROM users WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setLong(paramIndex++, id);
                    stmt.executeUpdate();
                  } catch (final java.sql.SQLException e) {
                    throw new com.example.DeleteMethodGeneratorTest.CustomException(e);
                  }
                }
                """);
    }

    @Test
    void shouldGenerateStatementFactoryDeleteMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("deleteUser");
        final var methodInfo = createDeleteFactoryMethod(
                "deleteUser",
                fixtureMethod.getReturnType(),
                List.of(),
                "buildDelete",
                sqlException,
                false,
                null,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public void deleteUser() throws java.sql.SQLException {
                  try (final var conn = dataSource.getConnection();
                  final var stmt = buildDelete(conn))
                   {
                    if (stmt == null) {
                      throw new java.lang.NullPointerException("Statement factory buildDelete returned null");
                    }
                    stmt.executeUpdate();
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    private DeleteMethodGenerator createGenerator() {
        final var statementBuilder = new StatementBuilder(
                new UnparameterizedStatement(),
                new PrepareStatement()
        );
        return new DeleteMethodGenerator(statementBuilder, type(SQLException.class));
    }

    private DeleteMethod createDeleteMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final StatementInfo statement,
            final TypeMirror packException,
            final boolean returnRowsAffected,
            final String customReturnType) {
        return createDeleteMethod(
                name,
                returnType,
                params,
                statement,
                packException,
                returnRowsAffected,
                customReturnType,
                null
        );
    }

    private DeleteMethod createDeleteMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final StatementInfo statement,
            final TypeMirror packException,
            final boolean returnRowsAffected,
            final String customReturnType,
            final OperationCustomize operationCustomize) {
        final DeleteMethod.DeleteMethodBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatement(statement)
                .withPackException(packException)
                .withAnnotations(List.of())
                .withOperationCustomize(operationCustomize)
                .asWriteType(CommandType.DELETE);
        return builder
                .withReturnRowsAffected(returnRowsAffected)
                .withCustomReturnType(customReturnType)
                .build();
    }

    private DeleteMethod createDeleteFactoryMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final String statementFactory,
            final TypeMirror packException,
            final boolean returnRowsAffected,
            final String customReturnType,
            final OperationCustomize operationCustomize) {
        final DeleteMethod.DeleteMethodBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatementFactory(statementFactory)
                .withPackException(packException)
                .withAnnotations(List.of())
                .withOperationCustomize(operationCustomize)
                .asWriteType(CommandType.DELETE);
        return builder
                .withReturnRowsAffected(returnRowsAffected)
                .withCustomReturnType(customReturnType)
                .build();
    }

    private InsertMethod createInsertMethod(final TypeMirror packException) {
        final InsertMethod.InsertMethodBuilder builder = MethodInfo.builder()
                .withName("insertUser")
                .withReturnType(explicitVoidType())
                .withStatement(statement("INSERT INTO users (name) VALUES ('test')", List.of()))
                .withPackException(packException)
                .withAnnotations(List.of())
                .asWriteType(CommandType.INSERT);
        return builder
                .withReturnRowsAffected(false)
                .build();
    }

    private UpdateMethod createUpdateMethod(final TypeMirror packException) {
        final UpdateMethod.UpdateMethodBuilder builder = MethodInfo.builder()
                .withName("updateUser")
                .withReturnType(explicitVoidType())
                .withStatement(statement("UPDATE users SET name = 'test'", List.of()))
                .withPackException(packException)
                .withAnnotations(List.of())
                .asWriteType(CommandType.UPDATE);
        return builder.withReturnRowsAffected(false).build();
    }

    private SimpleParamInfo simpleParam(final String name, final TypeMirror type) {
        return SimpleParamInfo.builder()
                .withName(name)
                .withType(type)
                .withCustomEnum(false)
                .withQueryParamName(name)
                .withConvertMethod(name)
                .withAnnotations(List.of())
                .withIgnore(false)
                .build();
    }

    private static StatementInfo statement(final String sql, final List<StatementParam> params) {
        return new StatementInfo(List.of(sql), params);
    }

    private ExecutableElement getMethod(final String methodName) {
        return ElementFilter.methodsIn(fixture.getEnclosedElements())
                .stream()
                .filter(m -> m.getSimpleName().toString().equals(methodName))
                .findFirst()
                .orElseThrow();
    }

    private TypeMirror explicitVoidType() {
        return getMethod("deleteUser").getReturnType();
    }

    private TypeMirror type(final Class<?> type) {
        return type(type.getCanonicalName());
    }

    private TypeMirror type(final String canonicalName) {
        return processingEnv.getElementUtils().getTypeElement(canonicalName).asType();
    }

}

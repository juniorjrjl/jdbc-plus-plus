package br.com.jdbcpp.processor.service.dao.write.update;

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
        resourcePath = "service/dao/write/update/UpdateMethodGeneratorTest.txt",
        packageName = "com.example"
)
class UpdateMethodGeneratorTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;
    @FixtureElement
    private TypeElement fixture;

    @Test
    void shouldUseInstanceOnlyForUpdateMethod() {
        final var sqlException = type(SQLException.class);
        final var generator = createGenerator();

        assertThat(generator.useInstance(createUpdateMethod(
                "updateUser",
                explicitVoidType(),
                List.of(),
                statement("UPDATE users SET name = 'test'", List.of()),
                sqlException,
                false,
                null
        ))).isTrue();
        assertThat(generator.useInstance(createInsertMethod(sqlException))).isFalse();
        assertThat(generator.useInstance(createDeleteMethod(sqlException))).isFalse();
    }

    @Test
    void shouldGenerateVoidUpdateMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("updateUser");
        final var fixtureParams = fixtureMethod.getParameters();
        final var methodInfo = createUpdateMethod(
                "updateUser",
                fixtureMethod.getReturnType(),
                List.of(
                        simpleParam("name", fixtureParams.get(0).asType()),
                        simpleParam("id", fixtureParams.get(1).asType())
                ),
                statement(
                        "UPDATE users SET name = ? WHERE id = ?",
                        List.of(
                                StatementParam.simple("name"),
                                StatementParam.simple("id")
                        )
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
                public void updateUser(final java.lang.String name, final long id) throws java.sql.SQLException {
                  final var statement = "UPDATE users SET name = ? WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
                    stmt.setLong(paramIndex++, id);
                    stmt.executeUpdate();
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateRowsAffectedUpdateMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("updateAllRowsAffected");
        final var methodInfo = createUpdateMethod(
                "updateAllRowsAffected",
                fixtureMethod.getReturnType(),
                List.of(),
                statement("UPDATE users SET active = false", List.of()),
                sqlException,
                true,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public int updateAllRowsAffected() throws java.sql.SQLException {
                  final var statement = "UPDATE users SET active = false";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement())
                   {
                    return stmt.executeUpdate(statement);
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateBoxedLongRowsAffectedUpdateMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("updateUserRowsAffected");
        final var fixtureParams = fixtureMethod.getParameters();
        final var methodInfo = createUpdateMethod(
                "updateUserRowsAffected",
                fixtureMethod.getReturnType(),
                List.of(
                        simpleParam("name", fixtureParams.get(0).asType()),
                        simpleParam("id", fixtureParams.get(1).asType())
                ),
                statement(
                        "UPDATE users SET name = ? WHERE id = ?",
                        List.of(
                                StatementParam.simple("name"),
                                StatementParam.simple("id")
                        )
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
                public java.lang.Long updateUserRowsAffected(final java.lang.String name, final long id) throws
                    java.sql.SQLException {
                  final var statement = "UPDATE users SET name = ? WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
                    stmt.setLong(paramIndex++, id);
                    return java.lang.Long.valueOf(stmt.executeUpdate());
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateReturningGeneratedKeyUpdateMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("updateUserReturningKey");
        final var fixtureParams = fixtureMethod.getParameters();
        final var methodInfo = createUpdateMethod(
                "updateUserReturningKey",
                fixtureMethod.getReturnType(),
                List.of(
                        simpleParam("name", fixtureParams.get(0).asType()),
                        simpleParam("id", fixtureParams.get(1).asType())
                ),
                statement(
                        "UPDATE users SET name = ? WHERE id = ?",
                        List.of(
                                StatementParam.simple("name"),
                                StatementParam.simple("id")
                        )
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
                public long updateUserReturningKey(final java.lang.String name, final long id) throws
                    java.sql.SQLException {
                  final var statement = "UPDATE users SET name = ? WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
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
    void shouldUseCustomReturnTypeForGeneratedKey() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("updateUserWithCustomReturnType");
        final var fixtureParams = fixtureMethod.getParameters();
        final var methodInfo = createUpdateMethod(
                "updateUserWithCustomReturnType",
                fixtureMethod.getReturnType(),
                List.of(
                        simpleParam("name", fixtureParams.get(0).asType()),
                        simpleParam("id", fixtureParams.get(1).asType())
                ),
                statement(
                        "UPDATE users SET name = ? WHERE id = ?",
                        List.of(
                                StatementParam.simple("name"),
                                StatementParam.simple("id")
                        )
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
                public java.lang.Object updateUserWithCustomReturnType(final java.lang.String name, final long id)
                    throws java.sql.SQLException {
                  final var statement = "UPDATE users SET name = ? WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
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
    void shouldWrapSqlExceptionWithCustomException() {
        final var customException = type("com.example.UpdateMethodGeneratorTest.CustomException");
        final var fixtureMethod = getMethod("updateUser");
        final var fixtureParams = fixtureMethod.getParameters();
        final var methodInfo = createUpdateMethod(
                "updateUser",
                fixtureMethod.getReturnType(),
                List.of(
                        simpleParam("name", fixtureParams.get(0).asType()),
                        simpleParam("id", fixtureParams.get(1).asType())
                ),
                statement(
                        "UPDATE users SET name = ? WHERE id = ?",
                        List.of(
                                StatementParam.simple("name"),
                                StatementParam.simple("id")
                        )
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
                public void updateUser(final java.lang.String name, final long id) {
                  final var statement = "UPDATE users SET name = ? WHERE id = ?";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
                    stmt.setLong(paramIndex++, id);
                    stmt.executeUpdate();
                  } catch (final java.sql.SQLException e) {
                    throw new com.example.UpdateMethodGeneratorTest.CustomException(e);
                  }
                }
                """);
    }

    @Test
    void shouldGenerateStatementFactoryRowsAffectedUpdateMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("updateAllRowsAffected");
        final var methodInfo = createUpdateFactoryMethod(
                "updateAllRowsAffected",
                fixtureMethod.getReturnType(),
                List.of(),
                "buildUpdateAll",
                sqlException,
                true,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public int updateAllRowsAffected() throws java.sql.SQLException {
                  try (final var conn = dataSource.getConnection();
                  final var stmt = buildUpdateAll(conn))
                   {
                    if (stmt == null) {
                      throw new java.lang.NullPointerException("Statement factory buildUpdateAll returned null");
                    }
                    return stmt.executeUpdate();
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    private UpdateMethodGenerator createGenerator() {
        final var statementBuilder = new StatementBuilder(
                new UnparameterizedStatement(),
                new PrepareStatement()
        );
        return new UpdateMethodGenerator(statementBuilder, type(SQLException.class));
    }

    private UpdateMethod createUpdateMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final StatementInfo statement,
            final TypeMirror packException,
            final boolean returnRowsAffected,
            final String customReturnType) {
        final UpdateMethod.UpdateMethodBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatement(statement)
                .withPackException(packException)
                .withAnnotations(List.of())
                .withOperationCustomize((OperationCustomize) null)
                .asWriteType(CommandType.UPDATE);
        return builder
                .withReturnRowsAffected(returnRowsAffected)
                .withCustomReturnType(customReturnType)
                .build();
    }

    private UpdateMethod createUpdateFactoryMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final String statementFactory,
            final TypeMirror packException,
            final boolean returnRowsAffected,
            final String customReturnType) {
        final UpdateMethod.UpdateMethodBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatementFactory(statementFactory)
                .withPackException(packException)
                .withAnnotations(List.of())
                .withOperationCustomize((OperationCustomize) null)
                .asWriteType(CommandType.UPDATE);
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

    private DeleteMethod createDeleteMethod(final TypeMirror packException) {
        final DeleteMethod.DeleteMethodBuilder builder = MethodInfo.builder()
                .withName("deleteUser")
                .withReturnType(explicitVoidType())
                .withStatement(statement("DELETE FROM users", List.of()))
                .withPackException(packException)
                .withAnnotations(List.of())
                .asWriteType(CommandType.DELETE);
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
        return getMethod("updateUser").getReturnType();
    }

    private TypeMirror type(final Class<?> type) {
        return type(type.getCanonicalName());
    }

    private TypeMirror type(final String canonicalName) {
        return processingEnv.getElementUtils().getTypeElement(canonicalName).asType();
    }

}

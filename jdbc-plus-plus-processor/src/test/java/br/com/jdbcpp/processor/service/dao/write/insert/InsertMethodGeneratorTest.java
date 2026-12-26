package br.com.jdbcpp.processor.service.dao.write.insert;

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
        resourcePath = "service/dao/write/insert/InsertMethodGeneratorTest.txt",
        packageName = "com.example"
)
class InsertMethodGeneratorTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;
    @FixtureElement
    private TypeElement fixture;

    @Test
    void shouldUseInstanceOnlyForInsertMethod() {
        final var sqlException = type(SQLException.class);
        final var generator = createGenerator();

        assertThat(generator.useInstance(createInsertMethod(
                "insertUser",
                explicitVoidType(),
                List.of(),
                statement("INSERT INTO users (name) VALUES ('test')", List.of()),
                sqlException,
                false,
                List.of(),
                null,
                null
        ))).isTrue();
        assertThat(generator.useInstance(createUpdateMethod(sqlException))).isFalse();
        assertThat(generator.useInstance(createDeleteMethod(sqlException))).isFalse();
    }

    @Test
    void shouldGenerateVoidInsertMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("insertUser");
        final var methodInfo = createInsertMethod(
                "insertUser",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("name", fixtureMethod)),
                statement(
                        "INSERT INTO users (name) VALUES (?)",
                        List.of(StatementParam.simple("name"))
                ),
                sqlException,
                false,
                List.of(),
                null,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public void insertUser(final java.lang.String name) throws java.sql.SQLException {
                  final var statement = "INSERT INTO users (name) VALUES (?)";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
                    stmt.executeUpdate();
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateReturningGeneratedKeyInsertMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("insertUserReturningKey");
        final var methodInfo = createInsertMethod(
                "insertUserReturningKey",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("name", fixtureMethod)),
                statement(
                        "INSERT INTO users (name) VALUES (?)",
                        List.of(StatementParam.simple("name"))
                ),
                sqlException,
                false,
                List.of("id"),
                null,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public long insertUserReturningKey(final java.lang.String name) throws java.sql.SQLException {
                  final var statement = "INSERT INTO users (name) VALUES (?)";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement, new String[] { "id" }))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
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
    void shouldGenerateRowsAffectedInsertMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("insertUserRowsAffected");
        final var methodInfo = createInsertMethod(
                "insertUserRowsAffected",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("name", fixtureMethod)),
                statement(
                        "INSERT INTO users (name) VALUES (?)",
                        List.of(StatementParam.simple("name"))
                ),
                sqlException,
                true,
                List.of(),
                null,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public int insertUserRowsAffected(final java.lang.String name) throws java.sql.SQLException {
                  final var statement = "INSERT INTO users (name) VALUES (?)";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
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
        final var fixtureMethod = getMethod("insertUserWithCustomReturnType");
        final var methodInfo = createInsertMethod(
                "insertUserWithCustomReturnType",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("name", fixtureMethod)),
                statement(
                        "INSERT INTO users (name) VALUES (?)",
                        List.of(StatementParam.simple("name"))
                ),
                sqlException,
                false,
                List.of("id"),
                "java.lang.String",
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.lang.Object insertUserWithCustomReturnType(final java.lang.String name) throws
                    java.sql.SQLException {
                  final var statement = "INSERT INTO users (name) VALUES (?)";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement, new String[] { "id" }))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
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
    void shouldUsePrimitiveCustomReturnTypeForGeneratedKey() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("insertUserWithCustomReturnType");
        final var methodInfo = createInsertMethod(
                "insertUserWithCustomReturnTypeLong",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("name", fixtureMethod)),
                statement(
                        "INSERT INTO users (name) VALUES (?)",
                        List.of(StatementParam.simple("name"))
                ),
                sqlException,
                false,
                List.of("id"),
                "long",
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.lang.Object insertUserWithCustomReturnTypeLong(final java.lang.String name) throws
                    java.sql.SQLException {
                  final var statement = "INSERT INTO users (name) VALUES (?)";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement, new String[] { "id" }))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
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
    void shouldUseResultSetMapForGeneratedKey() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("insertUserWithResultSetMap");
        final var operationCustomize = new OperationCustomize(null, "toUUID", null, List.of(), List.of());
        final var methodInfo = createInsertMethod(
                "insertUserWithResultSetMap",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("name", fixtureMethod)),
                statement(
                        "INSERT INTO users (name) VALUES (?)",
                        List.of(StatementParam.simple("name"))
                ),
                sqlException,
                false,
                List.of("id"),
                null,
                operationCustomize
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.lang.Object insertUserWithResultSetMap(final java.lang.String name) throws
                    java.sql.SQLException {
                  final var statement = "INSERT INTO users (name) VALUES (?)";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement, new String[] { "id" }))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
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
    void shouldUseFullColumnMapForGeneratedKey() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("insertUserFullMap");
        final var operationCustomize = new OperationCustomize(null, null, "mapInserted", List.of(), List.of());
        final var methodInfo = createInsertMethod(
                "insertUserFullMap",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("name", fixtureMethod)),
                statement(
                        "INSERT INTO users (name) VALUES (?)",
                        List.of(StatementParam.simple("name"))
                ),
                sqlException,
                false,
                List.of("id"),
                null,
                operationCustomize
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.lang.Object insertUserFullMap(final java.lang.String name) throws
                    java.sql.SQLException {
                  final var statement = "INSERT INTO users (name) VALUES (?)";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement, new String[] { "id" }))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
                    stmt.executeUpdate();
                    try (final var generatedKeys = stmt.getGeneratedKeys()) {
                      if (generatedKeys.next()) {
                        return mapInserted(generatedKeys);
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
        final var customException = type("com.example.InsertMethodGeneratorTest.CustomException");
        final var fixtureMethod = getMethod("insertUser");
        final var methodInfo = createInsertMethod(
                "insertUser",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("name", fixtureMethod)),
                statement(
                        "INSERT INTO users (name) VALUES (?)",
                        List.of(StatementParam.simple("name"))
                ),
                customException,
                false,
                List.of(),
                null,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public void insertUser(final java.lang.String name) {
                  final var statement = "INSERT INTO users (name) VALUES (?)";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setString(paramIndex++, name);
                    stmt.executeUpdate();
                  } catch (final java.sql.SQLException e) {
                    throw new com.example.InsertMethodGeneratorTest.CustomException(e);
                  }
                }
                """);
    }

    @Test
    void shouldGenerateStatementFactoryInsertMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("insertUser");
        final var methodInfo = createInsertFactoryMethod(
                "insertUser",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("name", fixtureMethod)),
                "buildInsert",
                sqlException,
                false,
                List.of(),
                null,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public void insertUser(final java.lang.String name) throws java.sql.SQLException {
                  try (final var conn = dataSource.getConnection();
                  final var stmt = buildInsert(name, conn))
                   {
                    if (stmt == null) {
                      throw new java.lang.NullPointerException("Statement factory buildInsert returned null");
                    }
                    stmt.executeUpdate();
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateStatementFactoryInsertReturningGeneratedKey() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("insertUserReturningKey");
        final var methodInfo = createInsertFactoryMethod(
                "insertUserReturningKey",
                fixtureMethod.getReturnType(),
                List.of(simpleParam("name", fixtureMethod)),
                "buildInsertReturningKey",
                sqlException,
                false,
                List.of("id"),
                null,
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public long insertUserReturningKey(final java.lang.String name) throws java.sql.SQLException {
                  try (final var conn = dataSource.getConnection();
                  final var stmt = buildInsertReturningKey(name, conn))
                   {
                    if (stmt == null) {
                      throw new java.lang.NullPointerException("Statement factory buildInsertReturningKey returned null");
                    }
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

    private InsertMethodGenerator createGenerator() {
        final var statementBuilder = new StatementBuilder(
                new UnparameterizedStatement(),
                new PrepareStatement()
        );
        return new InsertMethodGenerator(statementBuilder, type(SQLException.class));
    }

    private InsertMethod createInsertMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final StatementInfo statement,
            final TypeMirror packException,
            final boolean returnRowsAffected,
            final List<String> dataNameOrIndex,
            final String customReturnType,
            final OperationCustomize operationCustomize) {
        final InsertMethod.InsertMethodBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatement(statement)
                .withPackException(packException)
                .withAnnotations(List.of())
                .withOperationCustomize(operationCustomize)
                .asWriteType(CommandType.INSERT);
        return builder
                .withReturnRowsAffected(returnRowsAffected)
                .withDataNameOrIndex(dataNameOrIndex)
                .withCustomReturnType(customReturnType)
                .build();
    }

    private InsertMethod createInsertFactoryMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final String statementFactory,
            final TypeMirror packException,
            final boolean returnRowsAffected,
            final List<String> dataNameOrIndex,
            final String customReturnType,
            final OperationCustomize operationCustomize) {
        final InsertMethod.InsertMethodBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatementFactory(statementFactory)
                .withPackException(packException)
                .withAnnotations(List.of())
                .withOperationCustomize(operationCustomize)
                .asWriteType(CommandType.INSERT);
        return builder
                .withReturnRowsAffected(returnRowsAffected)
                .withDataNameOrIndex(dataNameOrIndex)
                .withCustomReturnType(customReturnType)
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

    private DeleteMethod createDeleteMethod(final TypeMirror packException) {
        final var builder = (DeleteMethod.DeleteMethodBuilder) MethodInfo.builder()
                .withName("deleteUser")
                .withReturnType(explicitVoidType())
                .withStatement(statement("DELETE FROM users", List.of()))
                .withPackException(packException)
                .withAnnotations(List.of())
                .asWriteType(CommandType.DELETE);
        return builder.withReturnRowsAffected(false).build();
    }

    private SimpleParamInfo simpleParam(final String name, final ExecutableElement method) {
        return SimpleParamInfo.builder()
                .withName(name)
                .withType(method.getParameters().getFirst().asType())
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
        return getMethod("insertUser").getReturnType();
    }

    private TypeMirror type(final Class<?> type) {
        return type(type.getCanonicalName());
    }

    private TypeMirror type(final String canonicalName) {
        return processingEnv.getElementUtils().getTypeElement(canonicalName).asType();
    }

}

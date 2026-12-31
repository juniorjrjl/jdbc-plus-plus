package br.com.jdbcpp.processor.service.dao.read.select;

import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;
import br.com.jdbcpp.processor.dto.ParamKind;
import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.QueryType;
import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.method.SelectCollectionMethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectNullableMethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectOptionalMethodInfo;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import br.com.jdbcpp.processor.dto.result.ConstructorStrategy;
import br.com.jdbcpp.processor.dto.result.SelectReturnStrategy;
import br.com.jdbcpp.processor.dto.result.SimpleResultStrategy;
import br.com.jdbcpp.processor.dto.statement.StatementInfo;
import br.com.jdbcpp.processor.dto.statement.StatementParam;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultSetDelegator;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultSimpleResult;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultSimpleResultList;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultUsingConstructor;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultUsingSetter;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultUsingBuilder;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultUsingStaticFactory;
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
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/read/select/SelectSingleMethodGeneratorTest.txt",
        packageName = "com.example"
)
class SelectSingleMethodGeneratorTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;
    @FixtureElement
    private TypeElement fixture;

    @Test
    void shouldUseInstanceOnlyForSelectNullableMethodInfo() {
        final var sqlException = type(SQLException.class);
        final var generator = createGenerator();

        final var nullable = createNullableMethod(
                "selectUser",
                type("com.example.SelectSingleMethodGeneratorTest.User"),
                List.of(),
                statement("SELECT id FROM users", List.of()),
                sqlException,
                ResultBuildStrategyType.CONSTRUCTOR,
                List.of(constructorStrategy("id", type(String.class)))
        );

        assertThat(generator.useInstance(nullable)).isTrue();
        assertThat(generator.useInstance(createOptionalMethod(sqlException))).isFalse();
        assertThat(generator.useInstance(createCollectionMethod(sqlException))).isFalse();
    }

    @Test
    void shouldGenerateNullableSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("selectUser");
        final var methodInfo = createNullableMethod(
                "selectUser",
                fixtureMethod.getReturnType(),
                List.of(),
                statement("SELECT id FROM users", List.of()),
                sqlException,
                ResultBuildStrategyType.CONSTRUCTOR,
                List.of(constructorStrategy("id", type(String.class)))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public com.example.SelectSingleMethodGeneratorTest.User selectUser() throws java.sql.SQLException {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    if (rs.next()) {
                      final var rsId = rs.getString("id");
                      final var model = new com.example.SelectSingleMethodGeneratorTest.User(rsId);
                      return model;
                    } else {
                      return null;
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateNullableStaticFactorySelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("selectUser");
        final var methodInfo = createNullableStaticFactoryMethod(
                "selectUser",
                fixtureMethod.getReturnType(),
                List.of(),
                statement("SELECT id FROM users", List.of()),
                sqlException,
                ResultBuildStrategyType.STATIC_FACTORY,
                List.of(constructorStrategy("id", type(String.class))),
                "from"
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public com.example.SelectSingleMethodGeneratorTest.User selectUser() throws java.sql.SQLException {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    if (rs.next()) {
                      final var rsId = rs.getString("id");
                      final var model = com.example.SelectSingleMethodGeneratorTest.User.from(rsId);
                      return model;
                    } else {
                      return null;
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateParameterizedNullableSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("selectUserById");
        final var idParam = SimpleParamInfo.builder()
                .withName("id")
                .withType(fixtureMethod.getParameters().getFirst().asType())
                .withCustomEnum(false)
                .withQueryParamName("id")
                .withConvertMethod("id")
                .withAnnotations(List.of())
                .withIgnore(false)
                .build();
        final var methodInfo = createNullableMethod(
                "selectUserById",
                fixtureMethod.getReturnType(),
                List.of(idParam),
                statement(
                        "SELECT id FROM users WHERE id = :id:",
                        List.of(StatementParam.simple("id"))
                ),
                sqlException,
                ResultBuildStrategyType.CONSTRUCTOR,
                List.of(constructorStrategy("id", type(String.class)))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public com.example.SelectSingleMethodGeneratorTest.User selectUserById(final long id) throws
                    java.sql.SQLException {
                  final var statement = "SELECT id FROM users WHERE id = :id:";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setLong(paramIndex++, id);
                    try (final var rs = stmt.executeQuery()) {
                      if (rs.next()) {
                        final var rsId = rs.getString("id");
                        final var model = new com.example.SelectSingleMethodGeneratorTest.User(rsId);
                        return model;
                      } else {
                        return null;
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
        final var customException = type("com.example.SelectSingleMethodGeneratorTest.CustomException");
        final var fixtureMethod = getMethod("selectUser");
        final var methodInfo = createNullableMethod(
                "selectUser",
                fixtureMethod.getReturnType(),
                List.of(),
                statement("SELECT id FROM users", List.of()),
                customException,
                ResultBuildStrategyType.CONSTRUCTOR,
                List.of(constructorStrategy("id", type(String.class)))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public com.example.SelectSingleMethodGeneratorTest.User selectUser() {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    if (rs.next()) {
                      final var rsId = rs.getString("id");
                      final var model = new com.example.SelectSingleMethodGeneratorTest.User(rsId);
                      return model;
                    } else {
                      return null;
                    }
                  } catch (final java.sql.SQLException e) {
                    throw new com.example.SelectSingleMethodGeneratorTest.CustomException(e);
                  }
                }
                """);
    }

    @Test
    void shouldGenerateNullableSelectMethodWithFullColumnMap() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("selectUser");
        final var operationCustomize = new OperationCustomize(null, null, "mapUser", List.of(), List.of());
        final var methodInfo = createNullableMethod(
                "selectUser",
                fixtureMethod.getReturnType(),
                List.of(),
                statement("SELECT id FROM users", List.of()),
                sqlException,
                ResultBuildStrategyType.SIMPLE_RESULT,
                List.of(),
                operationCustomize
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public com.example.SelectSingleMethodGeneratorTest.User selectUser() throws java.sql.SQLException {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    if (rs.next()) {
                      final var model = mapUser(rs);
                      return model;
                    } else {
                      return null;
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateNullableSelectMethodWithColumnMapRangeWithoutParameterIndex() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("selectUser");
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                null,
                List.of(),
                List.of(new ColumnMapRangeInfo("mapUser", 1, 1))
        );
        final var methodInfo = createNullableMethod(
                "selectUser",
                fixtureMethod.getReturnType(),
                List.of(),
                statement("SELECT id FROM users", List.of()),
                sqlException,
                ResultBuildStrategyType.CONSTRUCTOR,
                List.of(constructorStrategy("id", type(String.class))),
                operationCustomize
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public com.example.SelectSingleMethodGeneratorTest.User selectUser() throws java.sql.SQLException {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    if (rs.next()) {
                      final var rsId = mapUser(rs, 1);
                      final var model = new com.example.SelectSingleMethodGeneratorTest.User(rsId);
                      return model;
                    } else {
                      return null;
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateNullableSimpleResultSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var methodInfo = createNullableMethod(
                "findNameById",
                type(String.class),
                List.of(),
                statement("SELECT name FROM users", List.of()),
                sqlException,
                ResultBuildStrategyType.SIMPLE_RESULT,
                List.of(new SimpleResultStrategy(type(String.class), null))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.lang.String findNameById() throws java.sql.SQLException {
                  final var statement = "SELECT name FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    if (rs.next()) {
                      final var model = rs.getString(1);
                      return model;
                    } else {
                      return null;
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateNullablePrimitiveSimpleResultSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var intType = processingEnv.getTypeUtils().getPrimitiveType(TypeKind.INT);
        final var methodInfo = createNullableMethod(
                "countUsers",
                intType,
                List.of(),
                statement("SELECT COUNT(*) FROM users", List.of()),
                sqlException,
                ResultBuildStrategyType.SIMPLE_RESULT,
                List.of(new SimpleResultStrategy(intType, null))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public int countUsers() throws java.sql.SQLException {
                  final var statement = "SELECT COUNT(*) FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    if (rs.next()) {
                      final var model = rs.getInt(1);
                      return model;
                    } else {
                      return 0;
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateStatementFactorySelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("selectUser");
        final var methodInfo = createNullableFactoryMethod(
                "selectUser",
                fixtureMethod.getReturnType(),
                List.of(),
                "buildUser",
                sqlException,
                ResultBuildStrategyType.CONSTRUCTOR,
                List.of(constructorStrategy("id", type(String.class)))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public com.example.SelectSingleMethodGeneratorTest.User selectUser() throws java.sql.SQLException {
                  try (final var conn = dataSource.getConnection();
                  final var stmt = buildUser(conn))
                   {
                    if (stmt == null) {
                      throw new java.lang.NullPointerException("Statement factory buildUser returned null");
                    }
                    try (final var rs = stmt.executeQuery()) {
                      if (rs.next()) {
                        final var rsId = rs.getString("id");
                        final var model = new com.example.SelectSingleMethodGeneratorTest.User(rsId);
                        return model;
                      } else {
                        return null;
                      }
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateParameterizedStatementFactorySelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("selectUserById");
        final var idParam = SimpleParamInfo.builder()
                .withName("id")
                .withType(fixtureMethod.getParameters().getFirst().asType())
                .withCustomEnum(false)
                .withQueryParamName("id")
                .withConvertMethod("id")
                .withAnnotations(List.of())
                .withIgnore(false)
                .build();
        final var methodInfo = createNullableFactoryMethod(
                "selectUserById",
                fixtureMethod.getReturnType(),
                List.of(idParam),
                "buildUserById",
                sqlException,
                ResultBuildStrategyType.CONSTRUCTOR,
                List.of(constructorStrategy("id", type(String.class)))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public com.example.SelectSingleMethodGeneratorTest.User selectUserById(final long id) throws
                    java.sql.SQLException {
                  try (final var conn = dataSource.getConnection();
                  final var stmt = buildUserById(id, conn))
                   {
                    if (stmt == null) {
                      throw new java.lang.NullPointerException("Statement factory buildUserById returned null");
                    }
                    try (final var rs = stmt.executeQuery()) {
                      if (rs.next()) {
                        final var rsId = rs.getString("id");
                        final var model = new com.example.SelectSingleMethodGeneratorTest.User(rsId);
                        return model;
                      } else {
                        return null;
                      }
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    private SelectSingleMethodGenerator createGenerator() {
        final var statementBuilder = new StatementBuilder(
                new UnparameterizedStatement(),
                new PrepareStatement()
        );
        final var delegator = new SelectResultSetDelegator(
                new SelectResultUsingConstructor(),
                new SelectResultUsingSetter(),
                new SelectResultSimpleResult(),
                new SelectResultSimpleResultList(),
                new SelectResultUsingStaticFactory(),
                new SelectResultUsingBuilder()
        );
        return new SelectSingleMethodGenerator(delegator, statementBuilder, type(SQLException.class));
    }

    private SelectNullableMethodInfo createNullableMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final StatementInfo statement,
            final TypeMirror packException,
            final ResultBuildStrategyType strategyType,
            final List<SelectReturnStrategy<?>> strategies) {
        final SelectNullableMethodInfo.SelectNullableMethodInfoBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatement(statement)
                .withPackException(packException)
                .withAnnotations(List.of())
                .asReadType(QueryType.NULLABLE);
        return builder
                .withStrategyType(strategyType)
                .withStrategies(strategies)
                .build();
    }

    private SelectNullableMethodInfo createNullableStaticFactoryMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final StatementInfo statement,
            final TypeMirror packException,
            final ResultBuildStrategyType strategyType,
            final List<SelectReturnStrategy<?>> strategies,
            final String staticFactoryMethod) {
        final SelectNullableMethodInfo.SelectNullableMethodInfoBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatement(statement)
                .withPackException(packException)
                .withAnnotations(List.of())
                .asReadType(QueryType.NULLABLE);
        return builder
                .withStrategyType(strategyType)
                .withStrategies(strategies)
                .withStaticFactoryMethod(staticFactoryMethod)
                .build();
    }

    private SelectNullableMethodInfo createNullableMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final StatementInfo statement,
            final TypeMirror packException,
            final ResultBuildStrategyType strategyType,
            final List<SelectReturnStrategy<?>> strategies,
            final OperationCustomize operationCustomize) {
        final SelectNullableMethodInfo.SelectNullableMethodInfoBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatement(statement)
                .withPackException(packException)
                .withAnnotations(List.of())
                .withOperationCustomize(operationCustomize)
                .asReadType(QueryType.NULLABLE);
        return builder
                .withStrategyType(strategyType)
                .withStrategies(strategies)
                .build();
    }

    private SelectNullableMethodInfo createNullableFactoryMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final String statementFactory,
            final TypeMirror packException,
            final ResultBuildStrategyType strategyType,
            final List<SelectReturnStrategy<?>> strategies) {
        final SelectNullableMethodInfo.SelectNullableMethodInfoBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatementFactory(statementFactory)
                .withPackException(packException)
                .withAnnotations(List.of())
                .asReadType(QueryType.NULLABLE);
        return builder
                .withStrategyType(strategyType)
                .withStrategies(strategies)
                .build();
    }

    private SelectOptionalMethodInfo createOptionalMethod(final TypeMirror packException) {
        final SelectOptionalMethodInfo.SelectOptionalMethodInfoBuilder builder = MethodInfo.builder()
                .withName("findOptionalUser")
                .withReturnType(type(Optional.class))
                .withStatement(statement("SELECT id FROM users", List.of()))
                .withPackException(packException)
                .withAnnotations(List.of())
                .asReadType(QueryType.OPTIONAL);
        return builder
                .withStrategyType(ResultBuildStrategyType.SIMPLE_RESULT)
                .withContainerReturnTypeMirror(type(Optional.class))
                .build();
    }

    private SelectCollectionMethodInfo createCollectionMethod(final TypeMirror packException) {
        final SelectCollectionMethodInfo.SelectCollectionMethodInfoBuilder builder = MethodInfo.builder()
                .withName("findAllUsers")
                .withReturnType(type(List.class))
                .withStatement(statement("SELECT id FROM users", List.of()))
                .withPackException(packException)
                .withAnnotations(List.of())
                .asReadType(QueryType.COLLECTION);
        return builder
                .withStrategyType(ResultBuildStrategyType.SIMPLE_RESULT)
                .withContainerReturnTypeMirror(type(List.class))
                .withInstanceContainer(type(ArrayList.class))
                .build();
    }

    private static ConstructorStrategy constructorStrategy(final String name, final TypeMirror type) {
        return new ConstructorStrategy(name, type, ParamKind.JAVA_TYPE, List.of(), null, null, null);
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

    private TypeMirror type(final Class<?> type) {
        return type(type.getCanonicalName());
    }

    private TypeMirror type(final String canonicalName) {
        return processingEnv.getElementUtils().getTypeElement(canonicalName).asType();
    }

}

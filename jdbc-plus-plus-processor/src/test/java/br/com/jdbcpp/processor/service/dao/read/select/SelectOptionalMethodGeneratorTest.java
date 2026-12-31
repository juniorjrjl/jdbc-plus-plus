package br.com.jdbcpp.processor.service.dao.read.select;

import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;
import br.com.jdbcpp.processor.dto.ParamKind;
import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.QueryType;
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
import javax.lang.model.type.DeclaredType;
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
        resourcePath = "service/dao/read/select/SelectOptionalMethodGeneratorTest.txt",
        packageName = "com.example"
)
class SelectOptionalMethodGeneratorTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;
    @FixtureElement
    private TypeElement fixture;

    @Test
    void shouldUseInstanceOnlyForSelectOptionalMethodInfo() {
        final var sqlException = type(SQLException.class);
        final var generator = createGenerator();

        assertThat(generator.useInstance(createOptionalMethod(
                "selectOptionalUser",
                type("com.example.SelectOptionalMethodGeneratorTest.User"),
                List.of(),
                statement("SELECT id FROM users", List.of()),
                sqlException,
                List.of(constructorStrategy("id", type(String.class)))
        ))).isTrue();
        assertThat(generator.useInstance(createNullableMethod(sqlException))).isFalse();
        assertThat(generator.useInstance(createCollectionMethod(sqlException))).isFalse();
    }

    @Test
    void shouldGenerateOptionalSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("selectOptionalUser");
        final var methodInfo = createOptionalMethod(
                "selectOptionalUser",
                optionalElementType(fixtureMethod),
                List.of(),
                statement("SELECT id FROM users", List.of()),
                sqlException,
                List.of(constructorStrategy("id", type(String.class)))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.util.Optional<com.example.SelectOptionalMethodGeneratorTest.User> selectOptionalUser()
                    throws java.sql.SQLException {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    if (rs.next()) {
                      final var rsId = rs.getString("id");
                      final var model = new com.example.SelectOptionalMethodGeneratorTest.User(rsId);
                      return java.util.Optional.of(model);
                    } else {
                      return java.util.Optional.empty();
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateParameterizedOptionalSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("selectOptionalUserById");
        final var idParam = SimpleParamInfo.builder()
                .withName("id")
                .withType(fixtureMethod.getParameters().getFirst().asType())
                .withCustomEnum(false)
                .withQueryParamName("id")
                .withConvertMethod("id")
                .withAnnotations(List.of())
                .withIgnore(false)
                .build();
        final var methodInfo = createOptionalMethod(
                "selectOptionalUserById",
                optionalElementType(fixtureMethod),
                List.of(idParam),
                statement(
                        "SELECT id FROM users WHERE id = :id:",
                        List.of(StatementParam.simple("id"))
                ),
                sqlException,
                List.of(constructorStrategy("id", type(String.class)))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.util.Optional<com.example.SelectOptionalMethodGeneratorTest.User> selectOptionalUserById(
                    final long id) throws java.sql.SQLException {
                  final var statement = "SELECT id FROM users WHERE id = :id:";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setLong(paramIndex++, id);
                    try (final var rs = stmt.executeQuery()) {
                      if (rs.next()) {
                        final var rsId = rs.getString("id");
                        final var model = new com.example.SelectOptionalMethodGeneratorTest.User(rsId);
                        return java.util.Optional.of(model);
                      } else {
                        return java.util.Optional.empty();
                      }
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateOptionalSimpleResultSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var methodInfo = createOptionalMethod(
                "findOptionalName",
                type(String.class),
                List.of(),
                statement("SELECT name FROM users", List.of()),
                sqlException,
                ResultBuildStrategyType.SIMPLE_RESULT,
                List.of(new SimpleResultStrategy(type(String.class), null)),
                null
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.util.Optional<java.lang.String> findOptionalName() throws java.sql.SQLException {
                  final var statement = "SELECT name FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    if (rs.next()) {
                      final var model = rs.getString(1);
                      return java.util.Optional.of(model);
                    } else {
                      return java.util.Optional.empty();
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldWrapSqlExceptionWithCustomException() {
        final var customException = type("com.example.SelectOptionalMethodGeneratorTest.CustomException");
        final var fixtureMethod = getMethod("selectOptionalUser");
        final var methodInfo = createOptionalMethod(
                "selectOptionalUser",
                optionalElementType(fixtureMethod),
                List.of(),
                statement("SELECT id FROM users", List.of()),
                customException,
                List.of(constructorStrategy("id", type(String.class)))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.util.Optional<com.example.SelectOptionalMethodGeneratorTest.User> selectOptionalUser() {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    if (rs.next()) {
                      final var rsId = rs.getString("id");
                      final var model = new com.example.SelectOptionalMethodGeneratorTest.User(rsId);
                      return java.util.Optional.of(model);
                    } else {
                      return java.util.Optional.empty();
                    }
                  } catch (final java.sql.SQLException e) {
                    throw new com.example.SelectOptionalMethodGeneratorTest.CustomException(e);
                  }
                }
                """);
    }

    @Test
    void shouldGenerateOptionalSelectMethodWithFullColumnMap() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("selectOptionalUser");
        final var operationCustomize = new OperationCustomize(null, null, "mapUser", List.of(), List.of());
        final var methodInfo = createOptionalMethod(
                "selectOptionalUser",
                optionalElementType(fixtureMethod),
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
                public java.util.Optional<com.example.SelectOptionalMethodGeneratorTest.User> selectOptionalUser()
                    throws java.sql.SQLException {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    if (rs.next()) {
                      final var model = mapUser(rs);
                      return java.util.Optional.of(model);
                    } else {
                      return java.util.Optional.empty();
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateStatementFactoryOptionalSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("selectOptionalUser");
        final var methodInfo = createOptionalFactoryMethod(
                "selectOptionalUser",
                optionalElementType(fixtureMethod),
                List.of(),
                "buildOptionalUser",
                sqlException,
                List.of(constructorStrategy("id", type(String.class)))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.util.Optional<com.example.SelectOptionalMethodGeneratorTest.User> selectOptionalUser()
                    throws java.sql.SQLException {
                  try (final var conn = dataSource.getConnection();
                  final var stmt = buildOptionalUser(conn))
                   {
                    if (stmt == null) {
                      throw new java.lang.NullPointerException("Statement factory buildOptionalUser returned null");
                    }
                    try (final var rs = stmt.executeQuery()) {
                      if (rs.next()) {
                        final var rsId = rs.getString("id");
                        final var model = new com.example.SelectOptionalMethodGeneratorTest.User(rsId);
                        return java.util.Optional.of(model);
                      } else {
                        return java.util.Optional.empty();
                      }
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    private SelectOptionalMethodGenerator createGenerator() {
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
        return new SelectOptionalMethodGenerator(delegator, statementBuilder, type(SQLException.class));
    }

    private SelectOptionalMethodInfo createOptionalMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final StatementInfo statement,
            final TypeMirror packException,
            final List<SelectReturnStrategy<?>> strategies) {
        return createOptionalMethod(
                name,
                returnType,
                params,
                statement,
                packException,
                ResultBuildStrategyType.CONSTRUCTOR,
                strategies,
                null
        );
    }

    private SelectOptionalMethodInfo createOptionalMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final StatementInfo statement,
            final TypeMirror packException,
            final ResultBuildStrategyType strategyType,
            final List<SelectReturnStrategy<?>> strategies,
            final OperationCustomize operationCustomize) {
        final var optionalElement = processingEnv.getElementUtils()
                .getTypeElement(Optional.class.getCanonicalName());
        final var containerReturnType = processingEnv.getTypeUtils().getDeclaredType(
                optionalElement,
                returnType
        );
        final SelectOptionalMethodInfo.SelectOptionalMethodInfoBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatement(statement)
                .withPackException(packException)
                .withAnnotations(List.of())
                .withOperationCustomize(operationCustomize)
                .asReadType(QueryType.OPTIONAL);
        return builder
                .withStrategyType(strategyType)
                .withContainerReturnTypeMirror(containerReturnType)
                .withStrategies(strategies)
                .build();
    }

    private SelectOptionalMethodInfo createOptionalFactoryMethod(
            final String name,
            final TypeMirror returnType,
            final List<ParamInfo> params,
            final String statementFactory,
            final TypeMirror packException,
            final List<SelectReturnStrategy<?>> strategies) {
        final var optionalElement = processingEnv.getElementUtils()
                .getTypeElement(Optional.class.getCanonicalName());
        final var containerReturnType = processingEnv.getTypeUtils().getDeclaredType(
                optionalElement,
                returnType
        );
        final SelectOptionalMethodInfo.SelectOptionalMethodInfoBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(returnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatementFactory(statementFactory)
                .withPackException(packException)
                .withAnnotations(List.of())
                .asReadType(QueryType.OPTIONAL);
        return builder
                .withStrategyType(ResultBuildStrategyType.CONSTRUCTOR)
                .withContainerReturnTypeMirror(containerReturnType)
                .withStrategies(strategies)
                .build();
    }

    private SelectNullableMethodInfo createNullableMethod(final TypeMirror packException) {
        final SelectNullableMethodInfo.SelectNullableMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectUser")
                .withReturnType(type("com.example.SelectOptionalMethodGeneratorTest.User"))
                .withStatement(statement("SELECT id FROM users", List.of()))
                .withPackException(packException)
                .withAnnotations(List.of())
                .asReadType(QueryType.NULLABLE);
        return builder
                .withStrategyType(ResultBuildStrategyType.CONSTRUCTOR)
                .build();
    }

    private SelectCollectionMethodInfo createCollectionMethod(final TypeMirror packException) {
        final SelectCollectionMethodInfo.SelectCollectionMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectAllUsers")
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

    private static TypeMirror optionalElementType(final ExecutableElement method) {
        return ((DeclaredType) method.getReturnType()).getTypeArguments().getFirst();
    }

    private TypeMirror type(final Class<?> type) {
        return type(type.getCanonicalName());
    }

    private TypeMirror type(final String canonicalName) {
        return processingEnv.getElementUtils().getTypeElement(canonicalName).asType();
    }

}

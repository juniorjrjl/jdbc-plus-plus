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
import br.com.jdbcpp.processor.util.CollectionUtil;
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
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/read/select/SelectCollectionMethodGeneratorTest.txt",
        packageName = "com.example"
)
class SelectCollectionMethodGeneratorTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;
    @FixtureElement
    private TypeElement fixture;

    @Test
    void shouldUseInstanceOnlyForSelectCollectionMethodInfo() {
        final var sqlException = type(SQLException.class);
        final var userType = type("com.example.SelectCollectionMethodGeneratorTest.User");
        final var generator = createGenerator();

        assertThat(generator.useInstance(createCollectionMethod(
                "listUsers",
                userType,
                List.class,
                List.class,
                List.of(),
                statement("SELECT id FROM users", List.of()),
                sqlException,
                ResultBuildStrategyType.CONSTRUCTOR,
                List.of(constructorStrategy("id", type(String.class)))
        ))).isTrue();
        assertThat(generator.useInstance(createNullableMethod(sqlException, userType))).isFalse();
        assertThat(generator.useInstance(createOptionalMethod(sqlException, userType))).isFalse();
    }

    @Test
    void shouldGenerateListSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("listUsers");
        final var methodInfo = createCollectionMethod(
                "listUsers",
                collectionElementType(fixtureMethod),
                List.class,
                List.class,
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
                public java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> listUsers() throws
                    java.sql.SQLException {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    final java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> result = new java.util.ArrayList<>();
                    while (rs.next()) {
                      final var rsId = rs.getString("id");
                      final var model = new com.example.SelectCollectionMethodGeneratorTest.User(rsId);
                      result.add(model);
                    }
                    return result;
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateParameterizedListSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("listUsersById");
        final var idParam = SimpleParamInfo.builder()
                .withName("id")
                .withType(fixtureMethod.getParameters().getFirst().asType())
                .withCustomEnum(false)
                .withQueryParamName("id")
                .withConvertMethod("id")
                .withAnnotations(List.of())
                .withIgnore(false)
                .build();
        final var methodInfo = createCollectionMethod(
                "listUsersById",
                collectionElementType(fixtureMethod),
                List.class,
                List.class,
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
                public java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> listUsersById(
                    final long id) throws java.sql.SQLException {
                  final var statement = "SELECT id FROM users WHERE id = :id:";
                  try (final var conn = dataSource.getConnection();
                  final var stmt = conn.prepareStatement(statement))
                   {
                    var paramIndex = 1;
                    stmt.setLong(paramIndex++, id);
                    try (final var rs = stmt.executeQuery()) {
                      final java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> result = new java.util.ArrayList<>();
                      while (rs.next()) {
                        final var rsId = rs.getString("id");
                        final var model = new com.example.SelectCollectionMethodGeneratorTest.User(rsId);
                        result.add(model);
                      }
                      return result;
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateSetSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("setUsers");
        final var methodInfo = createCollectionMethod(
                "setUsers",
                collectionElementType(fixtureMethod),
                Set.class,
                Set.class,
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
                public java.util.Set<com.example.SelectCollectionMethodGeneratorTest.User> setUsers() throws
                    java.sql.SQLException {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    final java.util.Set<com.example.SelectCollectionMethodGeneratorTest.User> result = new java.util.HashSet<>();
                    while (rs.next()) {
                      final var rsId = rs.getString("id");
                      final var model = new com.example.SelectCollectionMethodGeneratorTest.User(rsId);
                      result.add(model);
                    }
                    return result;
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateCustomCollectionImplementationMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("linkedUsers");
        final var methodInfo = createCollectionMethod(
                "linkedUsers",
                collectionElementType(fixtureMethod),
                List.class,
                LinkedList.class,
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
                public java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> linkedUsers() throws
                    java.sql.SQLException {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    final java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> result = new java.util.LinkedList<>();
                    while (rs.next()) {
                      final var rsId = rs.getString("id");
                      final var model = new com.example.SelectCollectionMethodGeneratorTest.User(rsId);
                      result.add(model);
                    }
                    return result;
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateSimpleResultCollectionMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("listNames");
        final var nameType = collectionElementType(fixtureMethod);
        final var methodInfo = createCollectionMethod(
                "listNames",
                nameType,
                List.class,
                List.class,
                List.of(),
                statement("SELECT name FROM users", List.of()),
                sqlException,
                ResultBuildStrategyType.SIMPLE_RESULT,
                List.of(new SimpleResultStrategy(nameType, null))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.util.List<java.lang.String> listNames() throws java.sql.SQLException {
                  final var statement = "SELECT name FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    final java.util.List<java.lang.String> result = new java.util.ArrayList<>();
                    while (rs.next()) {
                      final var model = rs.getString(1);
                      result.add(model);
                    }
                    return result;
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldWrapSqlExceptionWithCustomException() {
        final var customException = type("com.example.SelectCollectionMethodGeneratorTest.CustomException");
        final var fixtureMethod = getMethod("listUsers");
        final var methodInfo = createCollectionMethod(
                "listUsers",
                collectionElementType(fixtureMethod),
                List.class,
                List.class,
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
                public java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> listUsers() {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    final java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> result = new java.util.ArrayList<>();
                    while (rs.next()) {
                      final var rsId = rs.getString("id");
                      final var model = new com.example.SelectCollectionMethodGeneratorTest.User(rsId);
                      result.add(model);
                    }
                    return result;
                  } catch (final java.sql.SQLException e) {
                    throw new com.example.SelectCollectionMethodGeneratorTest.CustomException(e);
                  }
                }
                """);
    }

    @Test
    void shouldGenerateListSelectMethodWithFullColumnMap() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("listUsers");
        final var operationCustomize = new OperationCustomize(null, null, "mapUser", List.of(), List.of());
        final var methodInfo = createCollectionMethod(
                "listUsers",
                collectionElementType(fixtureMethod),
                List.class,
                List.class,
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
                public java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> listUsers() throws
                    java.sql.SQLException {
                  final var statement = "SELECT id FROM users";
                  try(final var conn = dataSource.getConnection();
                  final var stmt = conn.createStatement();
                  final var rs = stmt.executeQuery(statement))
                   {
                    final java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> result = new java.util.ArrayList<>();
                    while (rs.next()) {
                      final var model = mapUser(rs);
                      result.add(model);
                    }
                    return result;
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    @Test
    void shouldGenerateParameterizedStatementFactoryCollectionSelectMethod() {
        final var sqlException = type(SQLException.class);
        final var fixtureMethod = getMethod("listUsersById");
        final var idParam = SimpleParamInfo.builder()
                .withName("id")
                .withType(fixtureMethod.getParameters().getFirst().asType())
                .withCustomEnum(false)
                .withQueryParamName("id")
                .withConvertMethod("id")
                .withAnnotations(List.of())
                .withIgnore(false)
                .build();
        final var methodInfo = createCollectionFactoryMethod(
                "listUsersById",
                collectionElementType(fixtureMethod),
                List.class,
                List.class,
                List.of(idParam),
                "buildUsersById",
                sqlException,
                ResultBuildStrategyType.CONSTRUCTOR,
                List.of(constructorStrategy("id", type(String.class)))
        );

        final var method = createGenerator()
                .build(methodInfo, "dataSource.getConnection()")
                .build();

        assertThat(method.toString()).isEqualToNormalizingNewlines("""
                @Override
                public java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> listUsersById(
                    final long id) throws java.sql.SQLException {
                  try (final var conn = dataSource.getConnection();
                  final var stmt = buildUsersById(id, conn))
                   {
                    if (stmt == null) {
                      throw new java.lang.NullPointerException("Statement factory buildUsersById returned null");
                    }
                    try (final var rs = stmt.executeQuery()) {
                      final java.util.List<com.example.SelectCollectionMethodGeneratorTest.User> result = new java.util.ArrayList<>();
                      while (rs.next()) {
                        final var rsId = rs.getString("id");
                        final var model = new com.example.SelectCollectionMethodGeneratorTest.User(rsId);
                        result.add(model);
                      }
                      return result;
                    }
                  } catch (final java.sql.SQLException e) {
                    throw e;
                  }
                }
                """);
    }

    private SelectCollectionMethodGenerator createGenerator() {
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
        final var collectionUtil = new CollectionUtil(processingEnv.getTypeUtils());
        return new SelectCollectionMethodGenerator(
                delegator,
                statementBuilder,
                collectionUtil,
                type(SQLException.class)
        );
    }

    private SelectCollectionMethodInfo createCollectionMethod(
            final String name,
            final TypeMirror elementReturnType,
            final Class<?> containerClass,
            final Class<?> instanceContainerClass,
            final List<ParamInfo> params,
            final StatementInfo statement,
            final TypeMirror packException,
            final ResultBuildStrategyType strategyType,
            final List<SelectReturnStrategy<?>> strategies) {
        return createCollectionMethod(
                name,
                elementReturnType,
                containerClass,
                instanceContainerClass,
                params,
                statement,
                packException,
                strategyType,
                strategies,
                null
        );
    }

    private SelectCollectionMethodInfo createCollectionMethod(
            final String name,
            final TypeMirror elementReturnType,
            final Class<?> containerClass,
            final Class<?> instanceContainerClass,
            final List<ParamInfo> params,
            final StatementInfo statement,
            final TypeMirror packException,
            final ResultBuildStrategyType strategyType,
            final List<SelectReturnStrategy<?>> strategies,
            final OperationCustomize operationCustomize) {
        final SelectCollectionMethodInfo.SelectCollectionMethodInfoBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(elementReturnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatement(statement)
                .withPackException(packException)
                .withAnnotations(List.of())
                .withOperationCustomize(operationCustomize)
                .asReadType(QueryType.COLLECTION);
        return builder
                .withStrategyType(strategyType)
                .withContainerReturnTypeMirror(parameterizedType(containerClass, elementReturnType))
                .withInstanceContainer(parameterizedType(instanceContainerClass, elementReturnType))
                .withStrategies(strategies)
                .build();
    }

    private SelectCollectionMethodInfo createCollectionFactoryMethod(
            final String name,
            final TypeMirror elementReturnType,
            final Class<?> containerClass,
            final Class<?> instanceContainerClass,
            final List<ParamInfo> params,
            final String statementFactory,
            final TypeMirror packException,
            final ResultBuildStrategyType strategyType,
            final List<SelectReturnStrategy<?>> strategies) {
        final SelectCollectionMethodInfo.SelectCollectionMethodInfoBuilder builder = MethodInfo.builder()
                .withName(name)
                .withReturnType(elementReturnType)
                .withParams(params)
                .withClassPropertyMap(Map.of())
                .withStatementFactory(statementFactory)
                .withPackException(packException)
                .withAnnotations(List.of())
                .asReadType(QueryType.COLLECTION);
        return builder
                .withStrategyType(strategyType)
                .withContainerReturnTypeMirror(parameterizedType(containerClass, elementReturnType))
                .withInstanceContainer(parameterizedType(instanceContainerClass, elementReturnType))
                .withStrategies(strategies)
                .build();
    }

    private SelectNullableMethodInfo createNullableMethod(final TypeMirror packException, final TypeMirror userType) {
        final SelectNullableMethodInfo.SelectNullableMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectUser")
                .withReturnType(userType)
                .withStatement(statement("SELECT id FROM users", List.of()))
                .withPackException(packException)
                .withAnnotations(List.of())
                .asReadType(QueryType.NULLABLE);
        return builder
                .withStrategyType(ResultBuildStrategyType.CONSTRUCTOR)
                .build();
    }

    private SelectOptionalMethodInfo createOptionalMethod(final TypeMirror packException, final TypeMirror userType) {
        final SelectOptionalMethodInfo.SelectOptionalMethodInfoBuilder builder = MethodInfo.builder()
                .withName("selectOptionalUser")
                .withReturnType(userType)
                .withStatement(statement("SELECT id FROM users", List.of()))
                .withPackException(packException)
                .withAnnotations(List.of())
                .asReadType(QueryType.OPTIONAL);
        return builder
                .withStrategyType(ResultBuildStrategyType.CONSTRUCTOR)
                .withContainerReturnTypeMirror(parameterizedType(Optional.class, userType))
                .build();
    }

    private static ConstructorStrategy constructorStrategy(final String name, final TypeMirror type) {
        return new ConstructorStrategy(name, type, ParamKind.JAVA_TYPE, List.of(), null, null, null);
    }

    private static StatementInfo statement(final String sql, final List<StatementParam> params) {
        return new StatementInfo(List.of(sql), params);
    }

    private TypeMirror parameterizedType(final Class<?> rawType, final TypeMirror elementType) {
        final var typeElement = processingEnv.getElementUtils().getTypeElement(rawType.getCanonicalName());
        return processingEnv.getTypeUtils().getDeclaredType(typeElement, elementType);
    }

    private static TypeMirror collectionElementType(final ExecutableElement method) {
        return ((DeclaredType) method.getReturnType()).getTypeArguments().getFirst();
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

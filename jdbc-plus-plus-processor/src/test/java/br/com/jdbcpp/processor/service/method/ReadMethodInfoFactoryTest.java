package br.com.jdbcpp.processor.service.method;

import br.com.jdbcpp.api.method.read.Query;
import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectCollectionMethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectNullableMethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectOptionalMethodInfo;
import br.com.jdbcpp.processor.dto.result.BuilderStrategyInfo;
import br.com.jdbcpp.processor.dto.result.SelectReturnStrategy;
import br.com.jdbcpp.processor.service.statement.StatementInfoFactory;
import br.com.jdbcpp.processor.util.CollectionUtil;
import br.com.jdbcpp.processor.util.TypeUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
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
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.BUILDER;
import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.CONSTRUCTOR;
import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.SETTER;
import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.SIMPLE_RESULT;
import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.STATIC_FACTORY;
import static java.util.Objects.requireNonNull;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith({MockitoExtension.class, MicroProcessorExtension.class})
@Fixture(
        resourcePath = "service/method/ReadMethodInfoFactoryTest.txt",
        packageName = "com.example"
)
class ReadMethodInfoFactoryTest {

    @Mock
    private BuildConstructorStrategy buildConstructorStrategy;
    @Mock
    private BuildSetterStrategy buildSetterStrategy;
    @Mock
    private BuildStaticFactoryStrategy buildStaticFactoryStrategy;
    @Mock
    private BuildBuilderStrategy buildBuilderStrategy;
    @Mock
    private TypeUtil typeUtil;
    @Mock
    private CollectionUtil collectionUtil;
    @ProcessingEnv
    private ProcessingEnvironment processingEnv;
    @FixtureElement
    private TypeElement fixture;

    @ParameterizedTest
    @ValueSource(strings = {"findNameById", "findAgeById", "findIdByName", "findActiveById"})
    void shouldCreateSimpleResultMethod(final String methodName) throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod(methodName);
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName(methodName)
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any(TypeMirror.class))).thenReturn(true);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getPackException()).isEqualTo(sqlException);
            assertThat(result.getReturnType()).isEqualTo(method.getReturnType());
            assertThat(((SelectNullableMethodInfo)result).getStrategyType()).isEqualTo(SIMPLE_RESULT);
            assertThat(((SelectNullableMethodInfo)result).getContainerReturnTypeMirror()).isNull();
            final var simpleStrategies = ((SelectNullableMethodInfo) result).getSimpleResultStrategies();
            assertThat(simpleStrategies).hasSize(1);
            assertThat(simpleStrategies.getFirst().getType()).isEqualTo(method.getReturnType());
            assertThat(simpleStrategies.getFirst().getResultSetIndex()).isOne();
        }
    }

    @Test
    void shouldRouteExplicitSimpleResultWithoutBuildingObjectStrategies() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod("findUserByIdWithSimpleResult");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findUserByIdWithSimpleResult")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any(TypeMirror.class))).thenReturn(false);
        when(typeUtil.isRecord(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(false);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result).isInstanceOf(SelectNullableMethodInfo.class);
            final var selectInfo = (SelectNullableMethodInfo) result;
            assertThat(selectInfo.getReturnType()).isEqualTo(method.getReturnType());
            assertThat(selectInfo.getStrategyType()).isEqualTo(SIMPLE_RESULT);
            assertThat(selectInfo.getSimpleResultStrategies()).hasSize(1);
            assertThat(selectInfo.getSimpleResultStrategies().getFirst().getType())
                    .isEqualTo(method.getReturnType());
            verifyNoInteractions(buildConstructorStrategy, buildSetterStrategy);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"findAllNames", "findAllAges"})
    void shouldCreateCollectionResultMethod(final String methodName) throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod(methodName);
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName(methodName)
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(true);
        when(collectionUtil.getCollectionElementType(any())).thenReturn(method.getReturnType());
        when(typeUtil.isNotSimpleType(any())).thenReturn(false);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getPackException()).isEqualTo(sqlException);
            final var returnType = ((DeclaredType) method.getReturnType()).getTypeArguments().getFirst();
            assertThat(result.getReturnType()).isEqualTo(returnType);
            assertThat(((SelectCollectionMethodInfo)result).getStrategyType()).isEqualTo(SIMPLE_RESULT);
            assertThat(((SelectCollectionMethodInfo)result).getContainerReturnTypeMirror()).isEqualTo(method.getReturnType());
            assertThat(((SelectCollectionMethodInfo)result).getInstanceContainer()).isEqualTo(method.getReturnType());
        }
    }

    @ParameterizedTest
    @ValueSource( strings = {"findUsersByName", "findUsersByActive"})
    void shouldCreateObjectResultMethod(final String methodName) throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod(methodName);
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName(methodName)
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenAnswer(invocation ->
                processingEnv.getTypeUtils().isSameType(invocation.getArgument(0), method.getReturnType()));
        when(typeUtil.isRecord(any())).thenReturn(false);

        final var strategies = List.<SelectReturnStrategy<?>>of();
        when(buildSetterStrategy.generateStrategyInfo(any())).thenReturn(strategies);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getPackException()).isEqualTo(sqlException);
            final var returnType = ((DeclaredType) method.getReturnType()).getTypeArguments().getFirst();
            assertThat(result.getReturnType()).isEqualTo(returnType);
            assertThat(((SelectCollectionMethodInfo)result).getStrategyType()).isEqualTo(SETTER);
            assertThat(((SelectCollectionMethodInfo)result).getSetterStrategies()).isEqualTo(strategies);
            assertThat(((SelectCollectionMethodInfo)result).getContainerReturnTypeMirror()).isEqualTo(method.getReturnType());
        }
    }

    @Test
    void shouldCreateCollectionWithConstructorStrategy() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var listType = processingEnv.getElementUtils().getTypeElement(List.class.getCanonicalName());
        final var user = processingEnv.getElementUtils().getTypeElement("com.example.ReadMethodInfoFactoryTest.User").asType();
        final var listUser = processingEnv.getTypeUtils().getDeclaredType(listType, user);

        final var method = getMethod("findUsersByNameWithConstructor");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findUsersByNameWithConstructor")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        final var returnType = ((DeclaredType) method.getReturnType()).getTypeArguments().getFirst();
        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(true);
        when(collectionUtil.getCollectionElementType(any())).thenReturn(returnType);
        when(typeUtil.isNotSimpleType(any())).thenReturn(true);
        when(typeUtil.isRecord(any())).thenReturn(true);
        when(typeUtil.buildContainerTypeMirror(any(), any())).thenReturn(listUser);

        final var strategies = List.<SelectReturnStrategy<?>>of();
        when(buildConstructorStrategy.generateStrategyInfo(any(), anyString())).thenReturn(strategies);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getPackException()).isEqualTo(sqlException);
            assertThat(result.getReturnType()).isEqualTo(returnType);
            assertThat(((SelectCollectionMethodInfo)result).getStrategyType()).isEqualTo(CONSTRUCTOR);
            assertThat(((SelectCollectionMethodInfo)result).getConstructorStrategies()).isEqualTo(strategies);
            assertThat(((SelectCollectionMethodInfo)result).getContainerReturnTypeMirror()).isEqualTo(method.getReturnType());
            assertThat(processingEnv.getTypeUtils().isSameType(((SelectCollectionMethodInfo)result).getInstanceContainer(), method.getReturnType())).isTrue();
        }
    }

    @ParameterizedTest
    @CsvSource({
            "findUsersByNameWithCustomList, java.util.List, java.util.LinkedList",
            "findUsersByIdWithCustomSet, java.util.Set, java.util.LinkedHashSet"
    })
    void shouldCreateMethodWithCustomInstanceContainer(final String methodName,
                                                       final String collectionInterfaceTypeName,
                                                       final String collectionTypeName) throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var collectionInterfaceType = processingEnv.getElementUtils().getTypeElement(collectionInterfaceTypeName);
        final var collectionType = processingEnv.getElementUtils().getTypeElement(collectionTypeName);
        final var user = processingEnv.getElementUtils().getTypeElement("com.example.ReadMethodInfoFactoryTest.User").asType();
        final var collectionInterfaceUser = processingEnv.getTypeUtils().getDeclaredType(collectionInterfaceType, user);
        final var collectionUser = processingEnv.getTypeUtils().getDeclaredType(collectionType, user);

        final var method = getMethod(methodName);
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName(methodName)
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(true);
        when(collectionUtil.getCollectionElementType(any())).thenReturn(method.getReturnType());
        when(typeUtil.isNotSimpleType(any())).thenReturn(false);
        when(typeUtil.buildContainerTypeMirror(any(), any())).thenReturn(collectionUser);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getPackException()).isEqualTo(sqlException);
            assertThat(result.getReturnType()).isEqualTo(user);
            assertThat(processingEnv.getTypeUtils().isSameType(((SelectCollectionMethodInfo)result).getContainerReturnTypeMirror(), collectionInterfaceUser)).isTrue();
            assertThat(((SelectCollectionMethodInfo)result).getInstanceContainer()).isEqualTo(collectionUser);
        }
    }

    @Test
    void shouldUseExplicitSetterStrategyWithCustomContainer() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var linkedListType = processingEnv.getElementUtils().getTypeElement(LinkedList.class.getCanonicalName());
        final var user = processingEnv.getElementUtils().getTypeElement("com.example.ReadMethodInfoFactoryTest.User").asType();
        final var linkedListUser = processingEnv.getTypeUtils().getDeclaredType(linkedListType, user);

        final var method = getMethod("findUsersByNameWithSetterAndCustomList");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findUsersByNameWithSetterAndCustomList")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(true);
        when(collectionUtil.getCollectionElementType(any())).thenReturn(method.getReturnType());
        when(typeUtil.isNotSimpleType(any())).thenReturn(true);
        when(typeUtil.isRecord(any())).thenReturn(false);
        when(typeUtil.buildContainerTypeMirror(any(), any())).thenReturn(linkedListUser);

        final var returnType = ((DeclaredType) method.getReturnType()).getTypeArguments().getFirst();

        final var strategies = List.<SelectReturnStrategy<?>>of();
        when(buildSetterStrategy.generateStrategyInfo(any())).thenReturn(strategies);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getPackException()).isEqualTo(sqlException);
            assertThat(result.getReturnType()).isEqualTo(returnType);
            assertThat(((SelectCollectionMethodInfo)result).getStrategyType()).isEqualTo(SETTER);
            assertThat(((SelectCollectionMethodInfo)result).getSetterStrategies()).isEqualTo(strategies);
            assertThat(((SelectCollectionMethodInfo)result).getContainerReturnTypeMirror()).isEqualTo(method.getReturnType());
            assertThat(((SelectCollectionMethodInfo)result).getInstanceContainer()).isEqualTo(linkedListUser);
        }
    }

    @Test
    void shouldUseExplicitConstructorStrategyWithCustomContainer() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var linkedListType = processingEnv.getElementUtils().getTypeElement(LinkedList.class.getCanonicalName());
        final var user = processingEnv.getElementUtils().getTypeElement("com.example.ReadMethodInfoFactoryTest.UserEntity").asType();
        final var linkedListUser = processingEnv.getTypeUtils().getDeclaredType(linkedListType, user);


        final var method = getMethod("findUsersByNameWithConstructorAndCustomList");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findUsersByNameWithConstructorAndCustomList")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(true);
        when(collectionUtil.getCollectionElementType(any())).thenReturn(method.getReturnType());
        when(typeUtil.isNotSimpleType(any())).thenReturn(true);
        when(typeUtil.isRecord(any())).thenReturn(false);
        when(typeUtil.buildContainerTypeMirror(any(), any())).thenReturn(linkedListUser);

        final var returnType = ((DeclaredType) method.getReturnType()).getTypeArguments().getFirst();

        final var strategies = List.<SelectReturnStrategy<?>>of();
        when(buildConstructorStrategy.generateStrategyInfo(any(), anyString())).thenReturn(strategies);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getPackException()).isEqualTo(sqlException);
            assertThat(result.getReturnType()).isEqualTo(returnType);
            assertThat(((SelectCollectionMethodInfo)result).getStrategyType()).isEqualTo(CONSTRUCTOR);
            assertThat(((SelectCollectionMethodInfo)result).getConstructorStrategies()).isEqualTo(strategies);
            assertThat(((SelectCollectionMethodInfo)result).getContainerReturnTypeMirror()).isEqualTo(method.getReturnType());
            assertThat(((SelectCollectionMethodInfo)result).getInstanceContainer()).isEqualTo(linkedListUser);
        }
    }

    @ParameterizedTest
    @CsvSource({
            "findOptionalUserById, com.example.ReadMethodInfoFactoryTest.User",
            "findOptionalNameById, java.lang.String"
    })
    void shouldCreateOptionalResultMethod(final String methodName, final String returnTypeName) throws Exception{
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod(methodName);
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var optionalType = processingEnv.getElementUtils().getTypeElement(Optional.class.getCanonicalName());
        final var returnType = processingEnv.getElementUtils().getTypeElement(returnTypeName).asType();
        final var optionalReturnType = processingEnv.getTypeUtils().getDeclaredType(optionalType, returnType);

        final var builder = MethodInfo.builder()
                .withName(methodName)
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(typeUtil.isOptionalType(any())).thenReturn(true);
        when(collectionUtil.isNotCollectionType(any())).thenReturn(true);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getPackException()).isEqualTo(sqlException);
            assertThat(result.getReturnType()).isEqualTo(returnType);
            assertThat(((SelectOptionalMethodInfo)result).getStrategyType()).isEqualTo(SETTER);
            assertThat(processingEnv.getTypeUtils().isSameType(((SelectOptionalMethodInfo)result).getContainerReturnTypeMirror(), optionalReturnType)).isTrue();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"findUserByIdWithConstructor", "findUserById"})
    void shouldCreateRecordResultMethod(final String methodName) throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod(methodName);
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName(methodName)
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(false);
        when(typeUtil.isRecord(any())).thenReturn(true);

        final var strategies = List.<SelectReturnStrategy<?>>of();
        when(buildConstructorStrategy.generateStrategyInfo(any(), anyString())).thenReturn(strategies);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getPackException()).isEqualTo(sqlException);
            assertThat(result.getReturnType()).isEqualTo(method.getReturnType());
            assertThat(((SelectNullableMethodInfo)result).getStrategyType()).isEqualTo(CONSTRUCTOR);
            assertThat(((SelectNullableMethodInfo)result).getConstructorStrategies()).isEqualTo(strategies);
            assertThat(((SelectNullableMethodInfo)result).getContainerReturnTypeMirror()).isNull();
        }
    }

    @Test
    void shouldUseExplicitSetterStrategy() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod("findUserByIdWithSetter");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findUserByIdWithSetter")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(false);
        when(typeUtil.isRecord(any())).thenReturn(false);

        final var strategies = List.<SelectReturnStrategy<?>>of();
        when(buildSetterStrategy.generateStrategyInfo(any())).thenReturn(strategies);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result).isInstanceOf(SelectNullableMethodInfo.class);
            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getPackException()).isEqualTo(sqlException);
            assertThat(result.getReturnType()).isEqualTo(method.getReturnType());
            assertThat(((SelectNullableMethodInfo) result).getStrategyType()).isEqualTo(SETTER);
            assertThat(((SelectNullableMethodInfo) result).getSetterStrategies()).isEqualTo(strategies);
            assertThat(((SelectNullableMethodInfo) result).getContainerReturnTypeMirror()).isNull();
        }
    }

    @Test
    void shouldUseCustomExceptionWhenProvided() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var customException = processingEnv.getElementUtils().getTypeElement("com.example.ReadMethodInfoFactoryTest.CustomException").asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod("findNameById");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findNameById")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(true);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, customException);

            assertThat(result).isInstanceOf(SelectNullableMethodInfo.class);
            assertThat(result.getPackException()).isEqualTo(customException);
            assertThat(result.getPackException()).isNotEqualTo(sqlException);
        }
    }

    @Test
    void shouldSkipDefaultStrategyAnalysisWhenFullColumnMapIsPresent() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod("findUserWithFullColumnMap");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findUserWithFullColumnMap")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result).isInstanceOf(SelectNullableMethodInfo.class);
            assertThat(result.getReturnType()).isEqualTo(method.getReturnType());
            final var selectInfo = (SelectNullableMethodInfo) result;
            assertThat(selectInfo.getStrategyType()).isEqualTo(SIMPLE_RESULT);
            assertThat(selectInfo.getConstructorStrategies()).isEmpty();
            assertThat(selectInfo.getSetterStrategies()).isEmpty();
            assertThat(selectInfo.getSimpleResultStrategies()).isEmpty();
            verifyNoInteractions(typeUtil, buildConstructorStrategy, buildSetterStrategy, buildStaticFactoryStrategy);
        }
    }

    @Test
    void shouldUseExplicitStaticFactoryStrategy() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod("findUserByIdWithStaticFactory");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findUserByIdWithStaticFactory")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(false);

        final var strategies = List.<SelectReturnStrategy<?>>of();
        when(buildStaticFactoryStrategy.generateStrategyInfo(any(), anyString(), anyString()))
                .thenReturn(strategies);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result).isInstanceOf(SelectNullableMethodInfo.class);
            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getPackException()).isEqualTo(sqlException);
            assertThat(result.getReturnType()).isEqualTo(method.getReturnType());
            final var selectInfo = (SelectNullableMethodInfo) result;
            assertThat(selectInfo.getStrategyType()).isEqualTo(STATIC_FACTORY);
            assertThat(selectInfo.getStaticFactoryStrategies()).isEqualTo(strategies);
            assertThat(selectInfo.getStaticFactoryMethod()).isEqualTo("from");
            assertThat(selectInfo.getConstructorStrategies()).isEmpty();
            verify(buildStaticFactoryStrategy)
                    .generateStrategyInfo(method.getReturnType(), "from", "findUserByIdWithStaticFactory");
        }
    }

    @Test
    void shouldRouteExplicitBuilderStrategyOnRecord() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod("findUserByIdWithBuilder");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findUserByIdWithBuilder")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(false);

        final var info = new BuilderStrategyInfo("builder", "", "", "build");
        final var strategies = List.<SelectReturnStrategy<?>>of();
        when(buildBuilderStrategy.resolve(any(), any(), anyString()))
                .thenReturn(new BuildBuilderStrategy.BuilderResolution(info, strategies));

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result).isInstanceOf(SelectNullableMethodInfo.class);
            final var selectInfo = (SelectNullableMethodInfo) result;
            assertThat(selectInfo.getStrategyType()).isEqualTo(BUILDER);
            assertThat(selectInfo.getBuilderInfo()).isEqualTo(info);
            assertThat(selectInfo.getBuilderStrategies()).isEqualTo(strategies);
            assertThat(selectInfo.getConstructorStrategies()).isEmpty();
            verify(buildBuilderStrategy).resolve(method.getReturnType(), info, "findUserByIdWithBuilder");
        }
    }

    @Test
    void shouldRejectBlankBuilderFactoryMethodName() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod("findUserByIdWithBlankBuilderFactory");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findUserByIdWithBlankBuilderFactory")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(false);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            assertThatThrownBy(() -> factory.create(builder, method, query, nullReadException))
                    .isInstanceOf(br.com.jdbcpp.processor.exception.InvalidSelectResultMappingException.class)
                    .hasMessageContaining("findUserByIdWithBlankBuilderFactory")
                    .hasMessageContaining("builderFactoryMethod");
        }

        verifyNoInteractions(buildBuilderStrategy);
    }

    @Test
    void shouldRejectBlankBuilderTerminalMethodName() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod("findUserByIdWithBlankBuilderTerminal");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findUserByIdWithBlankBuilderTerminal")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(false);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            assertThatThrownBy(() -> factory.create(builder, method, query, nullReadException))
                    .isInstanceOf(br.com.jdbcpp.processor.exception.InvalidSelectResultMappingException.class)
                    .hasMessageContaining("findUserByIdWithBlankBuilderTerminal")
                    .hasMessageContaining("builderTerminalMethod");
        }

        verifyNoInteractions(buildBuilderStrategy);
    }

    @Test
    void shouldRejectBlankStaticFactoryMethodName() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod("findUserByIdWithBlankStaticFactory");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findUserByIdWithBlankStaticFactory")
                .withParams(List.of())
                .withClassPropertyMap(Map.of());

        when(typeUtil.isSimpleType(any())).thenReturn(false);
        when(collectionUtil.isCollectionType(any())).thenReturn(false);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(List.of("test"), List.of());
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            assertThatThrownBy(() -> factory.create(builder, method, query, nullReadException))
                    .isInstanceOf(br.com.jdbcpp.processor.exception.InvalidSelectResultMappingException.class)
                    .hasMessageContaining("findUserByIdWithBlankStaticFactory")
                    .hasMessageContaining("factoryMethod");
        }

        verifyNoInteractions(buildStaticFactoryStrategy);
    }

    @Test
    void shouldNotCreateStaticStatementWhenStatementFactoryIsConfigured() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod("findNameWithStatementFactory");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findNameWithStatementFactory")
                .withParams(List.of())
                .withClassPropertyMap(Map.of())
                .withStatementFactory(query.statementFactory());

        when(typeUtil.isSimpleType(any(TypeMirror.class))).thenReturn(true);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result.getStatement()).isNull();
            assertThat(result.getStatementFactory()).isEqualTo("buildName");
            assertThat(result.hasStatementFactory()).isTrue();
            assertThat(((SelectNullableMethodInfo) result).getStrategyType()).isEqualTo(SIMPLE_RESULT);
            mockedFactory.verify(() -> StatementInfoFactory.create(anyString()), never());
        }
    }

    @Test
    void shouldTreatBlankStatementFactoryAsAbsent() throws Throwable {
        final var sqlException = processingEnv.getElementUtils().getTypeElement(SQLException.class.getCanonicalName()).asType();
        final var collection = processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType();
        final var nullReadException = processingEnv.getElementUtils().getTypeElement(Query.None.class.getCanonicalName()).asType();
        final var factory = createFactory(sqlException, nullReadException, collection);

        final var method = getMethod("findNameWithBlankStatementFactory");
        final var query = requireNonNull(method.getAnnotation(Query.class));

        final var builder = MethodInfo.builder()
                .withName("findNameWithBlankStatementFactory")
                .withParams(List.of())
                .withClassPropertyMap(Map.of())
                .withStatementFactory(query.statementFactory());

        when(typeUtil.isSimpleType(any(TypeMirror.class))).thenReturn(true);

        try (MockedStatic<StatementInfoFactory> mockedFactory = mockStatic(StatementInfoFactory.class)) {
            final var statementInfo = new br.com.jdbcpp.processor.dto.statement.StatementInfo(
                    List.of("SELECT name FROM users"),
                    List.of()
            );
            mockedFactory.when(() -> StatementInfoFactory.create(anyString())).thenReturn(statementInfo);

            final var result = factory.create(builder, method, query, nullReadException);

            assertThat(result.getStatement()).isEqualTo(statementInfo);
            assertThat(result.getStatementFactory()).isNull();
            assertThat(result.hasStatementFactory()).isFalse();
            mockedFactory.verify(() -> StatementInfoFactory.create("SELECT name FROM users"));
        }
    }

    private ExecutableElement getMethod(final String methodName) {
        return ElementFilter.methodsIn(fixture.getEnclosedElements())
                .stream()
                .filter(m -> m.getSimpleName().toString().equals(methodName))
                .findFirst()
                .orElseThrow();
    }

    private ReadMethodInfoFactory createFactory(final TypeMirror sqlException,
                                                final TypeMirror nullReadException,
                                                final  TypeMirror collection) {
        return new ReadMethodInfoFactory(
                processingEnv.getTypeUtils(),
                buildConstructorStrategy,
                buildSetterStrategy,
                buildStaticFactoryStrategy,
                buildBuilderStrategy,
                typeUtil,
                collectionUtil,
                nullReadException,
                sqlException,
                collection
        );
    }

}
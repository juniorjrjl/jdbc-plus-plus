package br.com.jdbcpp.processor.context;

import br.com.jdbcpp.api.method.write.Command;
import br.com.jdbcpp.api.method.read.Query;
import br.com.jdbcpp.processor.exception.ProcessorContextInitialization;
import br.com.jdbcpp.processor.facade.ProcessorFacade;
import br.com.jdbcpp.processor.service.DAOGenerator;
import br.com.jdbcpp.processor.service.constructor.ConstructorFactory;
import br.com.jdbcpp.processor.service.dao.read.select.SelectCollectionMethodGenerator;
import br.com.jdbcpp.processor.service.dao.read.select.SelectOptionalMethodGenerator;
import br.com.jdbcpp.processor.service.dao.read.select.SelectSingleMethodGenerator;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultSetDelegator;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultSimpleResult;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultSimpleResultList;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultUsingBuilder;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultUsingConstructor;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultUsingSetter;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultUsingStaticFactory;
import br.com.jdbcpp.processor.service.dao.statement.PrepareStatement;
import br.com.jdbcpp.processor.service.dao.statement.StatementBuilder;
import br.com.jdbcpp.processor.service.dao.statement.UnparameterizedStatement;
import br.com.jdbcpp.processor.service.dao.write.delete.DeleteMethodGenerator;
import br.com.jdbcpp.processor.service.dao.write.insert.InsertMethodGenerator;
import br.com.jdbcpp.processor.service.dao.write.update.UpdateMethodGenerator;
import br.com.jdbcpp.processor.service.method.BuildBuilderStrategy;
import br.com.jdbcpp.processor.service.method.BuildConstructorStrategy;
import br.com.jdbcpp.processor.service.method.BuildSetterStrategy;
import br.com.jdbcpp.processor.service.method.BuildStaticFactoryStrategy;
import br.com.jdbcpp.processor.service.method.MethodInfoDelegator;
import br.com.jdbcpp.processor.service.method.ReadMethodInfoFactory;
import br.com.jdbcpp.processor.service.method.WriteMethodInfoFactory;
import br.com.jdbcpp.processor.service.parameter.ClassParamInfoFactory;
import br.com.jdbcpp.processor.service.parameter.InputParamResolver;
import br.com.jdbcpp.processor.service.parameter.ParamPathExtractor;
import br.com.jdbcpp.processor.service.parameter.ParameterInfoDelegator;
import br.com.jdbcpp.processor.service.parameter.SimpleParamInfoFactory;
import br.com.jdbcpp.processor.service.validation.CustomizationValidator;
import br.com.jdbcpp.processor.service.validation.DAOValidator;
import br.com.jdbcpp.processor.service.validation.MethodValidator;
import br.com.jdbcpp.processor.util.ArrayUtil;
import br.com.jdbcpp.processor.util.CollectionUtil;
import br.com.jdbcpp.processor.util.TypeUtil;

import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;

import static java.util.Objects.isNull;

public class ProcessorContext {

    private static final String DATA_SOURCE_CANONICAL_NAME = DataSource.class.getCanonicalName();
    private static final String SQL_EXCEPTION_CANONICAL_NAME = SQLException.class.getCanonicalName();
    private static final String NULL_WRITE_EXCEPTION_CANONICAL_NAME = Command.None.class.getCanonicalName();
    private static final String NULL_READ_EXCEPTION_CANONICAL_NAME = Query.None.class.getCanonicalName();
    private static final String THROWABLE_CANONICAL_NAME = Throwable.class.getCanonicalName();
    private static final String LONG_CANONICAL_NAME = Long.class.getCanonicalName();
    private static final String INTEGER_CANONICAL_NAME = Integer.class.getCanonicalName();
    private static final String COLLECTION_CANONICAL_NAME = Collection.class.getCanonicalName();
    private static final String RESULT_SET_CANONICAL_NAME = ResultSet.class.getCanonicalName();
    private static final String CONNECTION_CANONICAL_NAME = Connection.class.getCanonicalName();
    private static final String PREPARED_STATEMENT_CANONICAL_NAME = PreparedStatement.class.getCanonicalName();
    private static final String RUNTIME_EXCEPTION_CANONICAL_NAME = RuntimeException.class.getCanonicalName();
    private static final String ERROR_CANONICAL_NAME = Error.class.getCanonicalName();

    private final ProcessorFacade processorFacade;

    public ProcessorContext(final RoundEnvironment roundEnvironment,
                            final ProcessingEnvironment processingEnvironment) throws ProcessorContextInitialization {
        final var types = processingEnvironment.getTypeUtils();
        final var elements = processingEnvironment.getElementUtils();
        final var filer = processingEnvironment.getFiler();

        final var dataSourceElement = resolveType(elements, DATA_SOURCE_CANONICAL_NAME, "DataSource");
        final var sqlExceptionElement = resolveType(elements, SQL_EXCEPTION_CANONICAL_NAME, "SQLException");
        final var nullWriteException = resolveType(elements, NULL_WRITE_EXCEPTION_CANONICAL_NAME, "NullWriteException");
        final var nullReadException = resolveType(elements, NULL_READ_EXCEPTION_CANONICAL_NAME, "NullReadException");
        final var throwableElement = resolveType(elements, THROWABLE_CANONICAL_NAME, "Throwable");
        final var longElement = resolveType(elements, LONG_CANONICAL_NAME, "Long");
        final var integerElement = resolveType(elements, INTEGER_CANONICAL_NAME, "Integer");
        final var collectionElement = resolveType(elements, COLLECTION_CANONICAL_NAME, "Collection");
        final var resultSetElement = resolveType(elements, RESULT_SET_CANONICAL_NAME, "ResultSet");
        final var connectionElement = resolveType(elements, CONNECTION_CANONICAL_NAME, "Connection");
        final var preparedStatementElement = resolveType(elements, PREPARED_STATEMENT_CANONICAL_NAME, "PreparedStatement");
        final var runtimeExceptionElement = resolveType(elements, RUNTIME_EXCEPTION_CANONICAL_NAME, "RuntimeException");
        final var errorElement = resolveType(elements, ERROR_CANONICAL_NAME, "Error");


        final var daoValidator = new DAOValidator(types, elements, DATA_SOURCE_CANONICAL_NAME, dataSourceElement);

        final var collectionUtil = new CollectionUtil(types);
        final var typeUtil = new TypeUtil(elements, types, collectionUtil);
        final var arrayUtil = new ArrayUtil(typeUtil);

        final var constructorFactory = new ConstructorFactory(arrayUtil, collectionUtil, types);

        final var inputParamResolver = new InputParamResolver(types, elements, typeUtil);
        final var simpleParamInfoFactory = new SimpleParamInfoFactory(
                inputParamResolver,
                arrayUtil,
                collectionUtil,
                typeUtil
        );
        final var classParamInfoFactory = new ClassParamInfoFactory(
                types,
                inputParamResolver,
                arrayUtil,
                collectionUtil,
                typeUtil
        );
        final var parameterInfoDelegator = new ParameterInfoDelegator(
                simpleParamInfoFactory,
                classParamInfoFactory,
                arrayUtil,
                collectionUtil,
                typeUtil
        );

        final var statementBuilder = new StatementBuilder(
                new UnparameterizedStatement(),
                new PrepareStatement()
        );
        final var selectResultSetDelegator = new SelectResultSetDelegator(
                new SelectResultUsingConstructor(),
                new SelectResultUsingSetter(),
                new SelectResultSimpleResult(),
                new SelectResultSimpleResultList(),
                new SelectResultUsingStaticFactory(),
                new SelectResultUsingBuilder()
        );
        final var daoGenerator = new DAOGenerator(
                List.of(new SelectCollectionMethodGenerator(selectResultSetDelegator, statementBuilder, collectionUtil, sqlExceptionElement),
                new SelectOptionalMethodGenerator(selectResultSetDelegator, statementBuilder, sqlExceptionElement),
                new SelectSingleMethodGenerator(selectResultSetDelegator, statementBuilder, sqlExceptionElement),
                new InsertMethodGenerator(statementBuilder, sqlExceptionElement),
                new UpdateMethodGenerator(statementBuilder, sqlExceptionElement),
                new DeleteMethodGenerator(statementBuilder, sqlExceptionElement))
        );

        final var methodValidator = new MethodValidator(
                types,
                longElement,
                integerElement,
                throwableElement,
                sqlExceptionElement
        );

        final var customizationValidator = new CustomizationValidator(
                elements,
                types,
                resultSetElement,
                connectionElement,
                preparedStatementElement,
                sqlExceptionElement,
                runtimeExceptionElement,
                errorElement
        );

        final var buildConstructorStrategy = new BuildConstructorStrategy(
                types,
                typeUtil,
                collectionUtil
        );
        final var buildSetterStrategy = new BuildSetterStrategy(
                types,
                typeUtil,
                collectionUtil
        );
        final var buildStaticFactoryStrategy = new BuildStaticFactoryStrategy(
                types,
                buildConstructorStrategy
        );
        final var buildBuilderStrategy = new BuildBuilderStrategy(
                types,
                elements,
                typeUtil,
                collectionUtil
        );
        final var readMethodInfoFactory = new ReadMethodInfoFactory(
                types,
                buildConstructorStrategy,
                buildSetterStrategy,
                buildStaticFactoryStrategy,
                buildBuilderStrategy,
                typeUtil,
                collectionUtil,
                nullReadException,
                sqlExceptionElement,
                collectionElement
        );

        final var writeMethodInfoFactory = new WriteMethodInfoFactory(
                sqlExceptionElement,
                nullWriteException,
                types
        );

        final var paramPathExtractor = new ParamPathExtractor();

        final var methodInfoDelegator = new MethodInfoDelegator(
                parameterInfoDelegator,
                paramPathExtractor,
                writeMethodInfoFactory,
                methodValidator,
                readMethodInfoFactory,
                typeUtil,
                customizationValidator
        );

        this.processorFacade = new ProcessorFacade(
                roundEnvironment,
                elements,
                daoValidator,
                constructorFactory,
                methodInfoDelegator,
                daoGenerator,
                filer
        );

    }

    public ProcessorFacade getProcessorFacade() {
        return processorFacade;
    }

    private static TypeMirror resolveType(final Elements elements,
                                          final String canonicalName,
                                          final String displayName) throws ProcessorContextInitialization {
        final var typeElement = elements.getTypeElement(canonicalName);
        if (isNull(typeElement)) {
            throw new ProcessorContextInitialization(displayName + " not found");
        }
        return typeElement.asType();
    }

}

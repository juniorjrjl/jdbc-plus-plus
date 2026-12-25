package br.com.jdbcpp.processor.service.method;

import br.com.jdbcpp.api.method.write.Command;
import br.com.jdbcpp.api.method.read.Query;
import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.parameter.ClassParamInfo;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.exception.InvalidInputParamException;
import br.com.jdbcpp.processor.exception.InvalidMethodSignatureException;
import br.com.jdbcpp.processor.exception.InvalidSelectResultMappingException;
import br.com.jdbcpp.processor.exception.MoreParamsThanStatementNeedException;
import br.com.jdbcpp.processor.service.method.customization.CustomizationFactory;
import br.com.jdbcpp.processor.service.parameter.ParamPathExtractor;
import br.com.jdbcpp.processor.service.parameter.ParameterInfoDelegator;
import br.com.jdbcpp.processor.service.validation.CustomizationValidator;
import br.com.jdbcpp.processor.service.validation.MethodValidator;
import br.com.jdbcpp.processor.util.AnnotationUtil;
import br.com.jdbcpp.processor.util.TypeUtil;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

public class MethodInfoDelegator {


    private final ParameterInfoDelegator parameterInfoDelegator;
    private final ParamPathExtractor paramPathExtractor;
    private final WriteMethodInfoFactory writeMethodInfoFactory;
    private final MethodValidator methodValidator;
    private final ReadMethodInfoFactory readMethodInfoFactory;
    private final TypeUtil typeUtil;
    private final CustomizationValidator customizationValidator;

    public MethodInfoDelegator(final ParameterInfoDelegator parameterInfoDelegator,
                               final ParamPathExtractor paramPathExtractor,
                               final WriteMethodInfoFactory writeMethodInfoFactory,
                               final MethodValidator methodValidator,
                               final ReadMethodInfoFactory readMethodInfoFactory,
                               final TypeUtil typeUtil,
                               final CustomizationValidator customizationValidator) {
        this.parameterInfoDelegator = parameterInfoDelegator;
        this.paramPathExtractor = paramPathExtractor;
        this.writeMethodInfoFactory = writeMethodInfoFactory;
        this.methodValidator = methodValidator;
        this.readMethodInfoFactory = readMethodInfoFactory;
        this.typeUtil = typeUtil;
        this.customizationValidator = customizationValidator;
    }

    public MethodInfo build(final ExecutableElement method) throws InvalidInputParamException,
            InvalidMethodSignatureException, MoreParamsThanStatementNeedException, InvalidSelectResultMappingException {
        final var params = parameterInfoDelegator.create(method);

        final Map<String, List<ParamInfo>> classPropertyMap =
                (params.size() == 1 && params.getFirst() instanceof ClassParamInfo classParamInfo) ?
                        paramPathExtractor.build(classParamInfo) :
                        Collections.emptyMap();

        final var methodAnnotations = method.getAnnotationMirrors().stream()
                .filter(AnnotationUtil::isNotJdbcppAnnotation)
                .toList();

        final var operationCustomize = CustomizationFactory.create(method);

        final var command = method.getAnnotation(Command.class);
        final var query = method.getAnnotation(Query.class);

        if (isNull(command) && isNull(query)) {
            final var message = String.format("Fail to get info from method %s", method.getSimpleName());
            throw  new InvalidMethodSignatureException(message, method);
        }

        final var annotationName = nonNull(command) ? "@Command" : "@Query";
        final var sqlValue = nonNull(command) ? command.value() : query.value();
        final var statementFactory = nonNull(command) ?
                command.statementFactory() :
                query.statementFactory();
        final var daoType = (TypeElement) method.getEnclosingElement();

        customizationValidator.validateStatementFactory(
                method,
                daoType,
                annotationName,
                sqlValue,
                statementFactory,
                operationCustomize
        );

        final var builder = MethodInfo.builder()
                .withName(method.getSimpleName().toString())
                .withParams(params)
                .withClassPropertyMap(classPropertyMap)
                .withStatementFactory(statementFactory)
                .withAnnotations(methodAnnotations)
                .withOperationCustomize(operationCustomize);

        final MethodInfo methodInfo;

        final var fullColumnMap = nonNull(operationCustomize) && nonNull(operationCustomize.fullColumnMap());

        if (nonNull(command)){
            methodInfo = buildWriteMethod(builder, method, command, fullColumnMap);
        } else {
            final var packException = typeUtil.getTypeMirrorFromClass(query::packException);
            methodInfo = readMethodInfoFactory.create(builder, method, query, packException);
            methodValidator.validateReadReturn(method);
        }

        customizationValidator.validateFullColumnMap(
                method,
                daoType,
                methodInfo.getReturnType(),
                operationCustomize
        );
        final var statement = methodInfo.getStatement();
        if (nonNull(statement)) {
            methodValidator.validateParams(
                    method,
                    methodInfo.getParams(),
                    methodInfo.getClassPropertyMap(),
                    statement.params()
            );
        }
        methodValidator.validateExceptionThrow(
                method,
                methodInfo.getPackException()
        );
        return methodInfo;
    }

    private MethodInfo buildWriteMethod(final MethodInfo.MethodInfoBuilder builder,
                                        final ExecutableElement method,
                                        final Command command,
                                        final boolean fullColumnMap
    ) throws InvalidMethodSignatureException{
        final var packException = typeUtil.getTypeMirrorFromClass(command::packException);
        final var methodInfo = writeMethodInfoFactory.create(
                builder.withReturnType(method.getReturnType()),
                command,
                packException
        );

        final var receivedClassType = methodInfo.getParams().size() == 1 &&
                methodInfo.getParams().getFirst() instanceof ClassParamInfo classParamInfo ?
                classParamInfo.getType() :
                null;
        methodValidator.validateWriteReturn(
                method,
                receivedClassType,
                command.returnRowsAffected(),
                command.commandType(),
                fullColumnMap
        );
        return methodInfo;
    }

}

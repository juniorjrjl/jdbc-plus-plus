package br.com.jdbcpp.processor.service.dao.read.select;

import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.dto.method.SelectCollectionMethodInfo;
import br.com.jdbcpp.processor.service.dao.read.ReadMethodGenerator;
import br.com.jdbcpp.processor.service.dao.read.select.result.SelectResultSetDelegator;
import br.com.jdbcpp.processor.service.dao.statement.StatementBuilder;
import br.com.jdbcpp.processor.util.CollectionUtil;
import com.palantir.javapoet.ClassName;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;

import javax.lang.model.type.TypeMirror;

public class SelectCollectionMethodGenerator extends ReadMethodGenerator<SelectCollectionMethodInfo> {

    private final SelectResultSetDelegator selectResultSetDelegator;
    private final CollectionUtil collectionUtil;

    public SelectCollectionMethodGenerator(final SelectResultSetDelegator selectResultSetDelegator,
                                           final StatementBuilder statementBuilder,
                                           final CollectionUtil collectionUtil,
                                           final TypeMirror sqlException) {
        super(statementBuilder, sqlException);
        this.selectResultSetDelegator = selectResultSetDelegator;
        this.collectionUtil = collectionUtil;
    }

    @Override
    public boolean useInstance(final MethodInfo methodInfo) {
        return methodInfo instanceof SelectCollectionMethodInfo;
    }

    @Override
    protected TypeName returnType(final SelectCollectionMethodInfo methodInfo) {
        return TypeName.get(methodInfo.getContainerReturnTypeMirror());
    }

    @Override
    protected void buildResult(final SelectCollectionMethodInfo methodInfo,
                               final MethodSpec.Builder methodBuilder) {
        final var containerReturnTypeMirror = methodInfo.getContainerReturnTypeMirror();
        final var instanceContainer = methodInfo.getInstanceContainer();
        final var collectionImpl = collectionUtil.getCollectionImplementation(instanceContainer);
        final var typeImpl = ClassName.bestGuess(collectionImpl);

        methodBuilder.addStatement("final $T result = new $T<>()", containerReturnTypeMirror, typeImpl);
        methodBuilder.beginControlFlow("while ($N.next())", RESULT_SET_VAR);

        selectResultSetDelegator.build(
                methodInfo,
                MODEL_VAR,
                RESULT_SET_VAR,
                methodBuilder
        );

        methodBuilder.addStatement("result.add(model)")
                .endControlFlow();

        methodBuilder.addStatement("return result");
    }

}

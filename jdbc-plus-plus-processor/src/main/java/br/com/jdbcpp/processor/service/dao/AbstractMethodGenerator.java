package br.com.jdbcpp.processor.service.dao;

import br.com.jdbcpp.processor.dto.method.MethodInfo;
import br.com.jdbcpp.processor.service.dao.statement.StatementBuilder;
import com.palantir.javapoet.AnnotationSpec;
import com.palantir.javapoet.ClassName;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.ParameterSpec;
import com.palantir.javapoet.TypeName;

import javax.lang.model.type.TypeMirror;
import java.util.List;

import static javax.lang.model.element.Modifier.FINAL;
import static javax.lang.model.element.Modifier.PUBLIC;

public abstract class AbstractMethodGenerator<T extends MethodInfo> implements MethodGenerator<T> {

    protected static final String CONNECTION_VAR = "conn";
    protected static final String STATEMENT_VAR = "stmt";
    protected static final String RESULT_SET_VAR = "rs";
    protected static final String MODEL_VAR = "model";

    protected final StatementBuilder statementBuilder;
    protected final TypeName sqlException;

    protected AbstractMethodGenerator(final StatementBuilder statementBuilder,
                                      final TypeMirror sqlException) {
        this.statementBuilder = statementBuilder;
        this.sqlException = TypeName.get(sqlException);
    }

    protected MethodSpec.Builder buildMethodSignature(final T methodInfo,
                                                      final TypeName receivedException) {
        final var methodBuilder = MethodSpec.methodBuilder(methodInfo.getName())
                .addAnnotation(AnnotationSpec.builder(ClassName.get("", "Override")).build())
                .addModifiers(PUBLIC)
                .returns(returnType(methodInfo));

        if (receivedException.equals(sqlException)) {
            methodBuilder.addException(sqlException);
        }

        methodInfo.getAnnotations().stream()
                .map(AnnotationSpec::get)
                .forEach(methodBuilder::addAnnotation);

        methodInfo.getParams().forEach(p -> {
            final var paramBuilder = ParameterSpec.builder(
                    TypeName.get(p.getType()),
                    p.getName(),
                    FINAL
            );

            p.getAnnotations().stream()
                    .map(AnnotationSpec::get)
                    .forEach(paramBuilder::addAnnotation);

            methodBuilder.addParameter(paramBuilder.build());
        });

        return methodBuilder;
    }

    protected TypeName returnType(final T methodInfo) {
        return TypeName.get(methodInfo.getReturnType());
    }

    protected void buildStatement(final MethodSpec.Builder methodBuilder,
                                  final T methodInfo,
                                  final String connectionCall,
                                  final List<String> returnedKeys) {
        statementBuilder.build(
                methodBuilder,
                methodInfo,
                CONNECTION_VAR,
                connectionCall,
                STATEMENT_VAR,
                RESULT_SET_VAR,
                returnedKeys
        );
    }

    protected MethodSpec.Builder appendCatch(final MethodSpec.Builder methodBuilder,
                                             final TypeName receivedException) {
        methodBuilder.nextControlFlow("catch (final $T e)", sqlException);

        if (receivedException.equals(sqlException)) {
            methodBuilder.addStatement("throw e");
        } else {
            methodBuilder.addStatement("throw new $T(e)", receivedException);
        }

        return methodBuilder.endControlFlow();
    }

}

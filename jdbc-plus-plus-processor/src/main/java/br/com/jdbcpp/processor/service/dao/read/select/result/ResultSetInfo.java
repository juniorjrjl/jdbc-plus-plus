package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.result.BuilderStrategyInfo;
import br.com.jdbcpp.processor.dto.result.ConstructorStrategy;
import br.com.jdbcpp.processor.dto.result.SetterStrategy;
import br.com.jdbcpp.processor.dto.result.SimpleResultStrategy;
import org.jspecify.annotations.Nullable;

import javax.lang.model.type.TypeMirror;
import java.util.List;

public interface ResultSetInfo {

    ResultBuildStrategyType getStrategyType();

    List<ConstructorStrategy> getConstructorStrategies();

    List<ConstructorStrategy> getStaticFactoryStrategies();

    @Nullable
    String getStaticFactoryMethod();

    @Nullable
    BuilderStrategyInfo getBuilderInfo();

    List<SetterStrategy> getBuilderStrategies();

    List<SetterStrategy> getSetterStrategies();

    List<SimpleResultStrategy> getSimpleResultStrategies();

    TypeMirror getReturnType();

    @Nullable
    default TypeMirror getContainerReturnTypeMirror(){
        return null;
    }

    @Nullable
    OperationCustomize getOperationCustomize();

}

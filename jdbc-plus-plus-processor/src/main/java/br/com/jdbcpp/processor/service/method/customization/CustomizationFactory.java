package br.com.jdbcpp.processor.service.method.customization;

import br.com.jdbcpp.api.method.customize.ColumnMapRange;
import br.com.jdbcpp.api.method.customize.InputMap;
import br.com.jdbcpp.api.method.customize.InputMapRange;
import br.com.jdbcpp.api.method.customize.ResultSetMap;
import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.InputMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import org.jspecify.annotations.Nullable;

import javax.lang.model.element.ExecutableElement;
import java.util.Arrays;
import java.util.Comparator;

public final class CustomizationFactory {

    private CustomizationFactory() {}

    @Nullable
    public static OperationCustomize create(final ExecutableElement method){
        final var resultSetMap = method.getAnnotation(ResultSetMap.class);
        final var resultSetMapper = resultSetMap == null ? null : resultSetMap.value();

        final var inputMapAnnotation = method.getAnnotation(InputMap.class);
        final var inputMap = inputMapAnnotation == null ? null : inputMapAnnotation.value();

        final var inputMapRanges = Arrays.stream(method.getAnnotationsByType(InputMapRange.class))
                .map(i -> new InputMapRangeInfo(i.value(), i.start(), i.end()))
                .sorted(Comparator.comparingInt(InputMapRangeInfo::start))
                .toList();

        final var columnMapRanges = Arrays.stream(method.getAnnotationsByType(ColumnMapRange.class))
                .map(i -> new ColumnMapRangeInfo(i.value(), i.start(), i.end()))
                .sorted(Comparator.comparingInt(ColumnMapRangeInfo::start))
                .toList();

        if (resultSetMapper == null && inputMap == null &&
                inputMapRanges.isEmpty() && columnMapRanges.isEmpty()) {
            return null;
        }

        return new OperationCustomize(
                inputMap,
                resultSetMapper,
                inputMapRanges,
                columnMapRanges
        );
    }

}

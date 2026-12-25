package br.com.jdbcpp.processor.dto.method.customization;

import org.jspecify.annotations.Nullable;
import java.util.List;

public record OperationCustomize(
        @Nullable
        String inputMap,
        @Nullable
        String resultSetMap,
        @Nullable
        String fullColumnMap,
        List<InputMapRangeInfo> inputMapRange,
        List<ColumnMapRangeInfo> columnMapRange
) {

    public boolean hasNoneInputMapRange(){
        return inputMapRange.isEmpty();
    }

}

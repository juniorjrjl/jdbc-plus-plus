package br.com.jdbcpp.processor.service.dao.statement;

import br.com.jdbcpp.processor.dto.method.customization.InputMapRangeInfo;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class InputMapRangePlan {

    private final Map<Integer, InputMapRangeInfo> rangesByStart;

    InputMapRangePlan(final List<InputMapRangeInfo> ranges,
                      final int parameterCount) {
        final var byStart = new HashMap<Integer, InputMapRangeInfo>();
        var previousEnd = 0;
        for (final var range : ranges) {
            if (range.start() < 1 || range.end() < range.start()) {
                throw new IllegalArgumentException(
                        "Invalid @InputMapRange for method " + range.method() + ": start must be >= 1 and end must be >= start"
                );
            }
            if (range.start() <= previousEnd) {
                throw new IllegalArgumentException(
                        "Overlapping @InputMapRange for method " + range.method()
                );
            }
            if (range.end() > parameterCount) {
                throw new IllegalArgumentException(
                        "Input map range for method " + range.method() + " exceeds statement parameter count " + parameterCount
                );
            }
            byStart.put(range.start(), range);
            previousEnd = range.end();
        }
        this.rangesByStart = Map.copyOf(byStart);
    }

    @Nullable
    InputMapRangeInfo rangeStartingAt(final int position) {
        return rangesByStart.get(position);
    }

    int columnsCovered(final InputMapRangeInfo range) {
        return (range.end() - range.start()) + 1;
    }

}

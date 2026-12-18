package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.util.Objects.nonNull;

final class ColumnMapRangePlan {

    record Segment(int strategyIndex,
                   int columnsCovered,
                   @Nullable
                   ColumnMapRangeInfo range) {

        boolean isCustomRange() {
            return nonNull(range);
        }
    }

    private final List<Segment> segments;

    private ColumnMapRangePlan(final List<Segment> segments) {
        this.segments = List.copyOf(segments);
    }

    static ColumnMapRangePlan of(final int strategyCount,
                                 final List<ColumnMapRangeInfo> ranges) {
        final Map<Integer, ColumnMapRangeInfo> rangesByStart = new HashMap<>();
        var previousEnd = 0;
        for (final var range : ranges) {
            if (range.start() < 1 || range.end() < range.start()) {
                throw new IllegalArgumentException(
                        "Invalid @ColumnMapRange for method " + range.method() + ": start must be >= 1 and end must be >= start"
                );
            }
            if (range.start() <= previousEnd) {
                throw new IllegalArgumentException(
                        "Overlapping @ColumnMapRange for method " + range.method()
                );
            }
            if (range.end() > strategyCount) {
                throw new IllegalArgumentException(
                        "Column map range for method " + range.method() + " exceeds result column count " + strategyCount
                );
            }
            rangesByStart.put(range.start(), range);
            previousEnd = range.end();
        }

        final var segments = new ArrayList<Segment>();
        var strategyIndex = 0;
        var columnPosition = 1;
        while (strategyIndex < strategyCount) {
            final var range = rangesByStart.get(columnPosition);
            if (nonNull(range)) {
                final var columnsCovered = (range.end() - range.start()) + 1;
                segments.add(new Segment(strategyIndex, columnsCovered, range));
                strategyIndex += columnsCovered;
                columnPosition += columnsCovered;
            } else {
                segments.add(new Segment(strategyIndex, 1, null));
                strategyIndex++;
                columnPosition++;
            }
        }

        return new ColumnMapRangePlan(segments);
    }

    List<Segment> segments() {
        return segments;
    }

}

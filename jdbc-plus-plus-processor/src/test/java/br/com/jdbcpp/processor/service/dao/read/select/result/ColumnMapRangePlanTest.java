package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import util.extension.Fixture;
import util.extension.MicroProcessorExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/read/select/result/ColumnMapRangePlanTest.txt",
        packageName = "com.example"
)
class ColumnMapRangePlanTest {

    @Test
    void shouldCreateDefaultSegmentsWithoutRanges() {
        final var plan = ColumnMapRangePlan.of(3, List.of());

        assertThat(plan.segments()).containsExactly(
                new ColumnMapRangePlan.Segment(0, 1, null),
                new ColumnMapRangePlan.Segment(1, 1, null),
                new ColumnMapRangePlan.Segment(2, 1, null)
        );
    }

    @Test
    void shouldCreateCustomSegmentAtStart() {
        final var range = new ColumnMapRangeInfo("mapUser", 1, 2);
        final var plan = ColumnMapRangePlan.of(3, List.of(range));

        assertThat(plan.segments()).containsExactly(
                new ColumnMapRangePlan.Segment(0, 2, range),
                new ColumnMapRangePlan.Segment(2, 1, null)
        );
    }

    @Test
    void shouldCreateMixedSegments() {
        final var range = new ColumnMapRangeInfo("mapUser", 2, 3);
        final var plan = ColumnMapRangePlan.of(4, List.of(range));

        assertThat(plan.segments()).containsExactly(
                new ColumnMapRangePlan.Segment(0, 1, null),
                new ColumnMapRangePlan.Segment(1, 2, range),
                new ColumnMapRangePlan.Segment(3, 1, null)
        );
    }

    @Test
    void shouldCreateMultipleCustomSegments() {
        final var first = new ColumnMapRangeInfo("mapFirst", 1, 1);
        final var second = new ColumnMapRangeInfo("mapSecond", 3, 4);
        final var plan = ColumnMapRangePlan.of(4, List.of(first, second));

        assertThat(plan.segments()).containsExactly(
                new ColumnMapRangePlan.Segment(0, 1, first),
                new ColumnMapRangePlan.Segment(1, 1, null),
                new ColumnMapRangePlan.Segment(2, 2, second)
        );
    }

    @Test
    void shouldSupportRangeCoveringAllStrategies() {
        final var range = new ColumnMapRangeInfo("mapUser", 1, 2);
        final var plan = ColumnMapRangePlan.of(2, List.of(range));

        assertThat(plan.segments()).containsExactly(
                new ColumnMapRangePlan.Segment(0, 2, range)
        );
    }

    @Test
    void shouldRejectInvalidStartOrEnd() {
        assertThatThrownBy(() -> ColumnMapRangePlan.of(
                1,
                List.of(new ColumnMapRangeInfo("mapUser", 0, 1))
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid @ColumnMapRange for method mapUser: start must be >= 1 and end must be >= start");

        assertThatThrownBy(() -> ColumnMapRangePlan.of(
                2,
                List.of(new ColumnMapRangeInfo("mapUser", 2, 1))
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid @ColumnMapRange for method mapUser: start must be >= 1 and end must be >= start");
    }

    @Test
    void shouldRejectOverlappingRanges() {
        assertThatThrownBy(() -> ColumnMapRangePlan.of(
                3,
                List.of(
                        new ColumnMapRangeInfo("mapFirst", 1, 2),
                        new ColumnMapRangeInfo("mapSecond", 2, 3)
                )
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Overlapping @ColumnMapRange for method mapSecond");
    }

    @Test
    void shouldRejectRangeExceedingStrategyCount() {
        assertThatThrownBy(() -> ColumnMapRangePlan.of(
                2,
                List.of(new ColumnMapRangeInfo("mapUser", 1, 3))
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Column map range for method mapUser exceeds result column count 2");
    }

}

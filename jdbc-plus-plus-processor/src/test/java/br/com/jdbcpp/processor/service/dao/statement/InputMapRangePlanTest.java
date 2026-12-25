package br.com.jdbcpp.processor.service.dao.statement;

import br.com.jdbcpp.processor.dto.method.customization.InputMapRangeInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import util.extension.Fixture;
import util.extension.MicroProcessorExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/statement/InputMapRangePlanTest.txt",
        packageName = "com.example"
)
class InputMapRangePlanTest {

    @Test
    void shouldReturnNullWhenNoRangeStartsAtPosition() {
        final var plan = new InputMapRangePlan(List.of(), 2);

        assertThat(plan.rangeStartingAt(1)).isNull();
        assertThat(plan.rangeStartingAt(2)).isNull();
    }

    @Test
    void shouldFindRangesByStartPositionAndComputeCoveredColumns() {
        final var first = new InputMapRangeInfo("mapFirst", 1, 2);
        final var second = new InputMapRangeInfo("mapSecond", 4, 4);
        final var plan = new InputMapRangePlan(List.of(first, second), 4);

        assertThat(plan.rangeStartingAt(1)).isSameAs(first);
        assertThat(plan.rangeStartingAt(2)).isNull();
        assertThat(plan.rangeStartingAt(4)).isSameAs(second);
        assertThat(plan.rangeStartingAt(5)).isNull();
        assertThat(plan.columnsCovered(first)).isEqualTo(2);
        assertThat(plan.columnsCovered(second)).isEqualTo(1);
    }

    @Test
    void shouldSupportRangeCoveringAllParameters() {
        final var range = new InputMapRangeInfo("mapAll", 1, 3);
        final var plan = new InputMapRangePlan(List.of(range), 3);

        assertThat(plan.rangeStartingAt(1)).isSameAs(range);
        assertThat(plan.columnsCovered(range)).isEqualTo(3);
    }

    @Test
    void shouldRejectInvalidStartOrEnd() {
        assertThatThrownBy(() -> new InputMapRangePlan(
                List.of(new InputMapRangeInfo("mapUser", 0, 1)),
                1
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid @InputMapRange for method mapUser: start must be >= 1 and end must be >= start");

        assertThatThrownBy(() -> new InputMapRangePlan(
                List.of(new InputMapRangeInfo("mapUser", 2, 1)),
                2
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid @InputMapRange for method mapUser: start must be >= 1 and end must be >= start");
    }

    @Test
    void shouldRejectOverlappingRanges() {
        assertThatThrownBy(() -> new InputMapRangePlan(
                List.of(
                        new InputMapRangeInfo("mapFirst", 1, 2),
                        new InputMapRangeInfo("mapSecond", 2, 3)
                ),
                3
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Overlapping @InputMapRange for method mapSecond");
    }

    @Test
    void shouldRejectRangeExceedingParameterCount() {
        assertThatThrownBy(() -> new InputMapRangePlan(
                List.of(new InputMapRangeInfo("mapUser", 1, 3)),
                2
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Input map range for method mapUser exceeds statement parameter count 2");
    }

}

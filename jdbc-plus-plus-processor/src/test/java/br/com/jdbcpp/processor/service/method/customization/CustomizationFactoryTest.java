package br.com.jdbcpp.processor.service.method.customization;

import br.com.jdbcpp.processor.dto.method.customization.ColumnMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.InputMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import util.extension.Fixture;
import util.extension.FixtureElement;
import util.extension.MicroProcessorExtension;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.ElementFilter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/method/customization/CustomizationFactoryTest.txt",
        packageName = "com.example"
)
class CustomizationFactoryTest {

    @FixtureElement
    private TypeElement fixture;

    @Test
    void shouldReturnNullWhenNoCustomizationAnnotations() {
        assertThat(CustomizationFactory.create(getMethod("noCustomization"))).isNull();
    }

    @Test
    void shouldCreateCustomizationWithInputMapOnly() {
        assertThat(CustomizationFactory.create(getMethod("inputMapOnly")))
                .isEqualTo(new OperationCustomize("mapInput", null, null, List.of(), List.of()));
    }

    @Test
    void shouldCreateCustomizationWithResultSetMapOnly() {
        assertThat(CustomizationFactory.create(getMethod("resultSetMapOnly")))
                .isEqualTo(new OperationCustomize(null, "mapResult", null, List.of(), List.of()));
    }

    @Test
    void shouldCreateCustomizationWithFullColumnMapOnly() {
        assertThat(CustomizationFactory.create(getMethod("fullColumnMapOnly")))
                .isEqualTo(new OperationCustomize(null, null, "mapFullColumn", List.of(), List.of()));
    }

    @Test
    void shouldSortInputMapRangesByStart() {
        assertThat(CustomizationFactory.create(getMethod("sortedInputMapRanges")))
                .isEqualTo(new OperationCustomize(
                        null,
                        null,
                        null,
                        List.of(
                                new InputMapRangeInfo("rangeOne", 1, 2),
                                new InputMapRangeInfo("rangeThree", 3, 4)
                        ),
                        List.of()
                ));
    }

    @Test
    void shouldSortColumnMapRangesByStart() {
        assertThat(CustomizationFactory.create(getMethod("sortedColumnMapRanges")))
                .isEqualTo(new OperationCustomize(
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new ColumnMapRangeInfo("columnOne", 1, 1),
                                new ColumnMapRangeInfo("columnTwo", 2, 3)
                        )
                ));
    }

    @Test
    void shouldCombineAllCustomizations() {
        assertThat(CustomizationFactory.create(getMethod("allCustomizations")))
                .isEqualTo(new OperationCustomize(
                        "mapAll",
                        "resultAll",
                        null,
                        List.of(new InputMapRangeInfo("rangeAll", 2, 2)),
                        List.of(new ColumnMapRangeInfo("columnAll", 1, 1))
                ));
    }

    private ExecutableElement getMethod(final String methodName) {
        return ElementFilter.methodsIn(fixture.getEnclosedElements())
                .stream()
                .filter(m -> m.getSimpleName().toString().equals(methodName))
                .findFirst()
                .orElseThrow();
    }

}

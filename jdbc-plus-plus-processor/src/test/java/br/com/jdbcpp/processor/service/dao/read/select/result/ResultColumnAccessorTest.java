package br.com.jdbcpp.processor.service.dao.read.select.result;

import br.com.jdbcpp.processor.dto.ParamKind;
import br.com.jdbcpp.processor.dto.result.ConstructorStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import util.extension.Fixture;
import util.extension.MicroProcessorExtension;
import util.extension.ProcessingEnv;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.type.TypeMirror;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/read/select/result/ResultColumnAccessorTest.txt",
        packageName = "com.example"
)
class ResultColumnAccessorTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldUseQuotedSnakeCaseColumnName() {
        final var strategy = strategy("firstName", null);

        assertThat(ResultColumnAccessor.columnAccessor(strategy)).isEqualTo("\"first_name\"");
    }

    @Test
    void shouldConvertAcronymsInColumnName() {
        final var strategy = strategy("userID", null);

        assertThat(ResultColumnAccessor.columnAccessor(strategy)).isEqualTo("\"user_id\"");
    }

    @Test
    void shouldUseSingleWordColumnName() {
        final var strategy = strategy("id", null);

        assertThat(ResultColumnAccessor.columnAccessor(strategy)).isEqualTo("\"id\"");
    }

    @Test
    void shouldPreferResultSetIndexWhenProvided() {
        final var strategy = strategy("firstName", 2);

        assertThat(ResultColumnAccessor.columnAccessor(strategy)).isEqualTo("2");
    }

    @Test
    void shouldSupportZeroResultSetIndex() {
        final var strategy = strategy("firstName", 0);

        assertThat(ResultColumnAccessor.columnAccessor(strategy)).isEqualTo("0");
    }

    private ConstructorStrategy strategy(final String name, final Integer resultSetIndex) {
        return new ConstructorStrategy(
                name,
                type(String.class),
                ParamKind.JAVA_TYPE,
                List.of(),
                null,
                resultSetIndex,
                null
        );
    }

    private TypeMirror type(final Class<?> type) {
        return processingEnv.getElementUtils().getTypeElement(type.getCanonicalName()).asType();
    }

}

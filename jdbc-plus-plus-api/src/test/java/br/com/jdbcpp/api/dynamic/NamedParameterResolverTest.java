package br.com.jdbcpp.api.dynamic;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NamedParameterResolverTest {

    @Test
    void shouldReturnSqlWithoutParametersUnchanged() {
        assertThat(NamedParameterResolver.resolve("SELECT * FROM users"))
                .isEqualTo("SELECT * FROM users");
    }

    @Test
    void shouldResolveSimpleParametersInSqlOrder() {
        final var resolved = NamedParameterResolver.resolve(
                "UPDATE users SET name = :name: WHERE id = :user_id2:"
        );

        assertThat(resolved)
                .isEqualTo("UPDATE users SET name = ? WHERE id = ?");
    }

    @Test
    void shouldResolveSimpleParameterAtStartAndEnd() {
        assertThat(NamedParameterResolver.resolve(":first: = :second:"))
                .isEqualTo("? = ?");
    }

    @Test
    void shouldPreservePostgresCastsAndNonParameterColons() {
        final var query = "SELECT '1'::int, value::text, :id:::text FROM t WHERE time = :time:";

        final var resolved = NamedParameterResolver.resolve(query);

        assertThat(resolved)
                .isEqualTo("SELECT '1'::int, value::text, ?::text FROM t WHERE time = ?");
    }

    @Test
    void shouldResolveAllMultiValuePlaceholdersUsingProvidedSize() {
        final var resolved = NamedParameterResolver.resolve(
                "SELECT * FROM users WHERE id IN :ids++: AND code IN :codes++:",
                3
        );

        assertThat(resolved)
                .isEqualTo("SELECT * FROM users WHERE id IN (?, ?, ?) AND code IN (?, ?, ?)");
    }

    @Test
    void shouldResolveZeroSizeMultiValueParameterToEmptyParentheses() {
        assertThat(NamedParameterResolver.resolve("WHERE id IN :ids++:", 0))
                .isEqualTo("WHERE id IN ()");
    }

    @Test
    void shouldRejectNegativeMultiValueSize() {
        assertThatThrownBy(() -> NamedParameterResolver.resolve("WHERE id IN :ids++:", -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-negative");
    }

    @Test
    void shouldRejectMultiValueParameterWithoutSize() {
        assertThatThrownBy(() -> NamedParameterResolver.resolve("WHERE id IN :ids++:"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No size provided for multi-value parameter: ids");
    }

    @Test
    void shouldResolveMultiValueParametersWithPerNameSuppliersAndEvaluateOnce() {
        final var idsCalls = new AtomicInteger();
        final var codesCalls = new AtomicInteger();
        final var counts = new HashMap<String, java.util.function.IntSupplier>();
        counts.put("ids", () -> {
            idsCalls.incrementAndGet();
            return 2;
        });
        counts.put("codes", () -> {
            codesCalls.incrementAndGet();
            return 1;
        });
        counts.put("unused", () -> {
            throw new AssertionError("unused count must not be evaluated");
        });

        final var resolved = NamedParameterResolver.resolve(
                "WHERE id IN :ids++: AND id IN :ids++: AND code IN :codes++:",
                counts
        );

        assertThat(resolved)
                .isEqualTo("WHERE id IN (?, ?) AND id IN (?, ?) AND code IN (?)");
        assertThat(idsCalls).hasValue(1);
        assertThat(codesCalls).hasValue(1);
    }

    @Test
    void shouldRejectMissingSupplierForMultiValueParameter() {
        final Map<String, java.util.function.IntSupplier> counts = Map.of();

        assertThatThrownBy(() -> NamedParameterResolver.resolve(
                "WHERE id IN :ids++:",
                counts
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No size provided for multi-value parameter: ids");
    }

    @Test
    void shouldRejectNegativeCountFromSupplier() {
        final Map<String, java.util.function.IntSupplier> counts = Map.of("ids", () -> -2);

        assertThatThrownBy(() -> NamedParameterResolver.resolve(
                "WHERE id IN :ids++:",
                counts
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-negative")
                .hasMessageContaining("ids");
    }

    @Test
    void shouldRejectNullQuery() {
        assertThatThrownBy(() -> NamedParameterResolver.resolve(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("query");
    }

}

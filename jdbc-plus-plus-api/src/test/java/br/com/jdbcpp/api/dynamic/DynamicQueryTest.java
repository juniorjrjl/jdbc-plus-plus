package br.com.jdbcpp.api.dynamic;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DynamicQueryTest {

    @Test
    void shouldComposeFragmentsInRegistrationOrderAndResolveParameters() {
        final var built = DynamicQuery.create("SELECT * FROM users")
                .append(" WHERE active = :active:")
                .append(" AND name = :name:")
                .build();

        assertThat(built.sql())
                .isEqualTo("SELECT * FROM users WHERE active = ? AND name = ?");
    }

    @Test
    void shouldResolveParametersInSelectInsertUpdateAndDeleteStatements() {
        assertThat(DynamicQuery.create(
                "SELECT id FROM users WHERE id = :id:"
        ).build().sql()).isEqualTo("SELECT id FROM users WHERE id = ?");

        assertThat(DynamicQuery.create(
                "INSERT INTO users (id, name) VALUES (:id:, :name:)"
        ).build().sql()).isEqualTo("INSERT INTO users (id, name) VALUES (?, ?)");

        assertThat(DynamicQuery.create(
                "UPDATE users SET name = :name: WHERE id = :id:"
        ).build().sql()).isEqualTo("UPDATE users SET name = ? WHERE id = ?");

        assertThat(DynamicQuery.create(
                "DELETE FROM users WHERE id = :id:"
        ).build().sql()).isEqualTo("DELETE FROM users WHERE id = ?");
    }

    @Test
    void shouldSupportQueryWithoutParametersAndWithoutBinders() throws SQLException {
        final var statement = preparedStatement();
        final var built = DynamicQuery.create("DELETE FROM users").build();

        assertThat(built.sql()).isEqualTo("DELETE FROM users");
        assertThat(built.bind(statement)).isSameAs(statement);
    }

    @Test
    void shouldSupportQueryComposedEntirelyOfConditionalFragments() throws SQLException {
        final var statement = preparedStatement();
        final var executedBinders = new ArrayList<String>();
        final var built = DynamicQuery.create("")
                .when(
                        () -> false,
                        "SELECT 1",
                        stmt -> executedBinders.add("excluded")
                )
                .when(
                        () -> true,
                        "SELECT 2",
                        stmt -> {
                            assertThat(stmt).isSameAs(statement);
                            executedBinders.add("included");
                        }
                )
                .build();

        assertThat(built.sql()).isEqualTo("SELECT 2");
        assertThat(executedBinders).isEmpty();

        assertThat(built.bind(statement)).isSameAs(statement);
        assertThat(executedBinders).containsExactly("included");
    }

    @Test
    void shouldEvaluateConditionsOnlyDuringBuildAndPreserveRegistrationOrder() {
        final var includeOptional = new AtomicBoolean(false);
        final var conditionCalls = new AtomicInteger();
        final var query = DynamicQuery.create("SELECT * FROM users WHERE 1 = 1")
                .append(" AND active = true")
                .when(
                        () -> {
                            conditionCalls.incrementAndGet();
                            return includeOptional.get();
                        },
                        " AND name = :name:"
                )
                .whenNot(
                        () -> {
                            conditionCalls.incrementAndGet();
                            return includeOptional.get();
                        },
                        " AND fallback = :fallback:"
                )
                .append(" ORDER BY id");

        assertThat(conditionCalls).hasValue(0);

        final var first = query.build();
        assertThat(first.sql()).isEqualTo(
                "SELECT * FROM users WHERE 1 = 1 AND active = true"
                        + " AND fallback = ? ORDER BY id"
        );
        assertThat(conditionCalls).hasValue(2);

        includeOptional.set(true);
        final var second = query.build();
        assertThat(second.sql()).isEqualTo(
                "SELECT * FROM users WHERE 1 = 1 AND active = true"
                        + " AND name = ? ORDER BY id"
        );
        assertThat(conditionCalls).hasValue(4);
    }

    @Test
    void shouldSupportBooleanConditionOverloads() throws SQLException {
        final var statement = preparedStatement();
        final var executedBinders = new ArrayList<String>();
        final var built = DynamicQuery.create("SELECT * FROM users")
                .when(true, " WHERE active = :active:", stmt -> executedBinders.add("when"))
                .whenNot(false, " AND deleted = :deleted:", stmt -> executedBinders.add("whenNot"))
                .when(false, " AND ignored = :ignored:", stmt -> executedBinders.add("excluded"))
                .build();

        assertThat(built.sql())
                .isEqualTo("SELECT * FROM users WHERE active = ? AND deleted = ?");
        built.bind(statement);
        assertThat(executedBinders).containsExactly("when", "whenNot");
    }

    @Test
    void shouldInvokeOnlyIncludedBindersInFragmentRegistrationOrder() throws SQLException {
        final var statement = preparedStatement();
        final var executedBinders = new ArrayList<String>();
        final var built = DynamicQuery.create(
                        "SELECT * FROM users",
                        stmt -> executedBinders.add("main")
                )
                .when(
                        () -> false,
                        " WHERE excluded = :excluded:",
                        stmt -> executedBinders.add("excluded")
                )
                .when(
                        () -> true,
                        " WHERE included = :included:",
                        stmt -> {
                            assertThat(stmt).isSameAs(statement);
                            executedBinders.add("included");
                        }
                )
                .append(
                        " AND extra = :extra:",
                        stmt -> executedBinders.add("extra")
                )
                .build();

        assertThat(executedBinders).isEmpty();

        assertThat(built.bind(statement)).isSameAs(statement);
        assertThat(executedBinders).containsExactly("main", "included", "extra");
    }

    @Test
    void shouldResolveMultiValueParametersUsingFragmentSize() {
        final var built = DynamicQuery.create("SELECT * FROM users WHERE 1 = 1")
                .when(() -> true, " AND id IN :ids++:", 3)
                .whenNot(() -> false, " AND code IN :codes++:", 2)
                .append(" AND role IN :roles++:", 1)
                .build();

        assertThat(built.sql()).isEqualTo(
                "SELECT * FROM users WHERE 1 = 1 AND id IN (?, ?, ?)"
                        + " AND code IN (?, ?) AND role IN (?)"
        );
    }

    @Test
    void shouldNotRequireSizeForExcludedMultiValueFragment() {
        final var built = DynamicQuery.create("SELECT * FROM users")
                .when(() -> false, " WHERE id IN :ids++:", stmt -> {
                })
                .build();

        assertThat(built.sql()).isEqualTo("SELECT * FROM users");
    }

    @Test
    void shouldRejectIncludedMultiValueFragmentWithoutSize() {
        assertThatThrownBy(() -> DynamicQuery.create(
                "SELECT * FROM users WHERE id IN :ids++:"
        ).build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No size provided for multi-value parameter: ids");
    }

    @Test
    void shouldRejectNegativeFragmentSize() {
        assertThatThrownBy(() -> DynamicQuery.create("SELECT 1")
                .append(" WHERE id IN :ids++:", -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-negative");

        assertThatThrownBy(() -> DynamicQuery.create("SELECT 1")
                .whenNot(() -> false, " WHERE id IN :ids++:", -1, stmt -> {
                }))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-negative");
    }

    @Test
    void shouldKeepSqlAndBindersSynchronizedInBuiltQuerySnapshot() throws SQLException {
        final var statement = preparedStatement();
        final var include = new AtomicBoolean(true);
        final var binderCalls = new AtomicInteger();
        final var query = DynamicQuery.create("SELECT * FROM users")
                .when(
                        include::get,
                        " WHERE id = :id:",
                        stmt -> binderCalls.incrementAndGet()
                );

        final var built = query.build();
        include.set(false);

        assertThat(built.sql()).isEqualTo("SELECT * FROM users WHERE id = ?");
        assertThat(built.bind(statement)).isSameAs(statement);
        assertThat(binderCalls).hasValue(1);

        final var rebuilt = query.build();
        assertThat(rebuilt.sql()).isEqualTo("SELECT * FROM users");
        rebuilt.bind(statement);
        assertThat(binderCalls).hasValue(1);
    }

    @Test
    void shouldPropagateSqlExceptionFromBinderAndStopInvokingLaterBinders() {
        final var statement = preparedStatement();
        final var laterBinderCalls = new AtomicInteger();
        final var built = DynamicQuery.create("SELECT 1")
                .append(" WHERE id = :id:", stmt -> {
                    throw new SQLException("bind failed");
                })
                .append(" AND name = :name:", stmt -> laterBinderCalls.incrementAndGet())
                .build();

        assertThatThrownBy(() -> built.bind(statement))
                .isInstanceOf(SQLException.class)
                .hasMessage("bind failed");
        assertThat(laterBinderCalls).hasValue(0);
    }

    private static PreparedStatement preparedStatement() {
        return (PreparedStatement) Proxy.newProxyInstance(
                DynamicQueryTest.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> null
        );
    }

}

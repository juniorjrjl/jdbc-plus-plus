package br.com.jdbcpp.api.dynamic;

import org.jspecify.annotations.Nullable;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static java.util.Objects.requireNonNull;

/**
 * Composes dynamic SQL fragments and resolves JDBC++ named parameters.
 * <p>
 * Fragments are registered with their optional parameter-binding callbacks and are composed in
 * registration order. Conditional fragments are evaluated only when the query is built. Named
 * parameters follow the existing JDBC++ conventions:
 * </p>
 * <ul>
 *     <li>{@code :name:} resolves to a single {@code ?} placeholder.</li>
 *     <li>{@code :name++:} resolves to a parenthesized list of {@code ?} placeholders. The fragment
 *     overloads accepting a size use that size for every {@code :name++:} parameter in the
 *     fragment.</li>
 * </ul>
 * <p>
 * Binding callbacks are consumer-owned and receive the {@link PreparedStatement} to configure.
 * Because standard JDBC fixes a prepared statement's SQL when the statement is created, the
 * consumer must obtain the resolved SQL from {@link #build()}, create the prepared statement, and
 * then invoke {@link BuiltQuery#bind(PreparedStatement)}. This class never creates connections or
 * prepared statements.
 * </p>
 */
public final class DynamicQuery {

    private final List<Fragment> fragments = new ArrayList<>();

    private DynamicQuery(final String mainSql, @Nullable final StatementBinder binder) {
        fragments.add(new Fragment(
                () -> true,
                requireNonNull(mainSql, "mainSql"),
                binder,
                null
        ));
    }

    /**
     * Creates a query starting with the given main SQL statement.
     *
     * @param mainSql the main SQL statement
     * @return a new dynamic query
     */
    public static DynamicQuery create(final String mainSql) {
        return new DynamicQuery(mainSql, null);
    }

    /**
     * Creates a query starting with the given main SQL statement and its optional parameter binder.
     *
     * @param mainSql the main SQL statement
     * @param binder the consumer-owned binder for parameters in the main SQL
     * @return a new dynamic query
     */
    public static DynamicQuery create(final String mainSql, final StatementBinder binder) {
        return new DynamicQuery(
                mainSql,
                requireNonNull(binder, "binder")
        );
    }

    /**
     * Appends an unconditional SQL fragment.
     *
     * @param sql the SQL fragment
     * @return this query
     */
    public DynamicQuery append(final String sql) {
        return addFragment(() -> true, sql, null, null);
    }

    /**
     * Appends an unconditional SQL fragment with an optional parameter-binding callback.
     *
     * @param sql the SQL fragment
     * @param binder the consumer-owned binder for parameters in the fragment, or {@code null}
     *               when the fragment has no parameters to bind
     * @return this query
     */
    public DynamicQuery append(final String sql, @Nullable final StatementBinder binder) {
        return addFragment(() -> true, sql, binder, null);
    }

    /**
     * Appends an unconditional SQL fragment containing a multi-value named parameter.
     *
     * @param sql the SQL fragment
     * @param multiValueSize the size used for every {@code :name++:} parameter in the fragment
     * @return this query
     */
    public DynamicQuery append(final String sql, final int multiValueSize) {
        return addFragment(
                () -> true,
                sql,
                null,
                requireNonNegativeSize(multiValueSize)
        );
    }

    /**
     * Appends an unconditional SQL fragment containing a multi-value named parameter with an
     * optional parameter-binding callback.
     *
     * @param sql the SQL fragment
     * @param multiValueSize the size used for every {@code :name++:} parameter in the fragment
     * @param binder the consumer-owned binder for parameters in the fragment, or {@code null}
     *               when the fragment has no parameters to bind
     * @return this query
     */
    public DynamicQuery append(final String sql,
                               final int multiValueSize,
                               @Nullable final StatementBinder binder) {
        return addFragment(
                () -> true,
                sql,
                binder,
                requireNonNegativeSize(multiValueSize)
        );
    }

    /**
     * Appends a SQL fragment when the condition is {@code true} during build time.
     *
     * @param condition the condition stored until build time
     * @param sql the SQL fragment
     * @return this query
     */
    public DynamicQuery when(final boolean condition, final String sql) {
        return when(() -> condition, sql);
    }

    /**
     * Appends a SQL fragment with an optional parameter-binding callback when the condition is
     * {@code true} during build time.
     *
     * @param condition the condition stored until build time
     * @param sql the SQL fragment
     * @param binder the consumer-owned binder for parameters in the fragment, or {@code null}
     *               when the fragment has no parameters to bind
     * @return this query
     */
    public DynamicQuery when(final boolean condition,
                             final String sql,
                             @Nullable final StatementBinder binder) {
        return when(() -> condition, sql, binder);
    }

    /**
     * Appends a SQL fragment containing a multi-value named parameter when the condition is
     * {@code true} during build time.
     *
     * @param condition the condition stored until build time
     * @param sql the SQL fragment
     * @param multiValueSize the size used for every {@code :name++:} parameter in the fragment
     * @return this query
     */
    public DynamicQuery when(final boolean condition,
                             final String sql,
                             final int multiValueSize) {
        return when(() -> condition, sql, multiValueSize);
    }

    /**
     * Appends a SQL fragment containing a multi-value named parameter with an optional
     * parameter-binding callback when the condition is {@code true} during build time.
     *
     * @param condition the condition stored until build time
     * @param sql the SQL fragment
     * @param multiValueSize the size used for every {@code :name++:} parameter in the fragment
     * @param binder the consumer-owned binder for parameters in the fragment, or {@code null}
     *               when the fragment has no parameters to bind
     * @return this query
     */
    public DynamicQuery when(final boolean condition,
                             final String sql,
                             final int multiValueSize,
                             @Nullable final StatementBinder binder) {
        return when(() -> condition, sql, multiValueSize, binder);
    }

    /**
     * Appends a SQL fragment when the supplied condition evaluates to {@code true} during build
     * time.
     *
     * @param condition the condition evaluated when the query is built
     * @param sql the SQL fragment
     * @return this query
     */
    public DynamicQuery when(final BooleanSupplier condition, final String sql) {
        return addFragment(condition, sql, null, null);
    }

    /**
     * Appends a SQL fragment with an optional parameter-binding callback when the supplied
     * condition evaluates to {@code true} during build time.
     *
     * @param condition the condition evaluated when the query is built
     * @param sql the SQL fragment
     * @param binder the consumer-owned binder for parameters in the fragment, or {@code null}
     *               when the fragment has no parameters to bind
     * @return this query
     */
    public DynamicQuery when(final BooleanSupplier condition,
                             final String sql,
                             @Nullable final StatementBinder binder) {
        return addFragment(condition, sql, binder, null);
    }

    /**
     * Appends a SQL fragment containing a multi-value named parameter when the supplied condition
     * evaluates to {@code true} during build time.
     *
     * @param condition the condition evaluated when the query is built
     * @param sql the SQL fragment
     * @param multiValueSize the size used for every {@code :name++:} parameter in the fragment
     * @return this query
     */
    public DynamicQuery when(final BooleanSupplier condition,
                             final String sql,
                             final int multiValueSize) {
        return when(condition, sql, multiValueSize, null);
    }

    /**
     * Appends a SQL fragment containing a multi-value named parameter with an optional
     * parameter-binding callback when the supplied condition evaluates to {@code true} during
     * build time.
     *
     * @param condition the condition evaluated when the query is built
     * @param sql the SQL fragment
     * @param multiValueSize the size used for every {@code :name++:} parameter in the fragment
     * @param binder the consumer-owned binder for parameters in the fragment, or {@code null}
     *               when the fragment has no parameters to bind
     * @return this query
     */
    public DynamicQuery when(final BooleanSupplier condition,
                             final String sql,
                             final int multiValueSize,
                             @Nullable final StatementBinder binder) {
        return addFragment(
                condition,
                sql,
                binder,
                requireNonNegativeSize(multiValueSize)
        );
    }

    /**
     * Appends a SQL fragment when the condition is {@code false} during build time.
     *
     * @param condition the condition stored until build time
     * @param sql the SQL fragment
     * @return this query
     */
    public DynamicQuery whenNot(final boolean condition, final String sql) {
        return whenNot(() -> condition, sql);
    }

    /**
     * Appends a SQL fragment with an optional parameter-binding callback when the condition is
     * {@code false} during build time.
     *
     * @param condition the condition stored until build time
     * @param sql the SQL fragment
     * @param binder the consumer-owned binder for parameters in the fragment, or {@code null}
     *               when the fragment has no parameters to bind
     * @return this query
     */
    public DynamicQuery whenNot(final boolean condition,
                                final String sql,
                                @Nullable final StatementBinder binder) {
        return whenNot(() -> condition, sql, binder);
    }

    /**
     * Appends a SQL fragment containing a multi-value named parameter when the condition is
     * {@code false} during build time.
     *
     * @param condition the condition stored until build time
     * @param sql the SQL fragment
     * @param multiValueSize the size used for every {@code :name++:} parameter in the fragment
     * @return this query
     */
    public DynamicQuery whenNot(final boolean condition,
                                final String sql,
                                final int multiValueSize) {
        return whenNot(() -> condition, sql, multiValueSize);
    }

    /**
     * Appends a SQL fragment containing a multi-value named parameter with an optional
     * parameter-binding callback when the condition is {@code false} during build time.
     *
     * @param condition the condition stored until build time
     * @param sql the SQL fragment
     * @param multiValueSize the size used for every {@code :name++:} parameter in the fragment
     * @param binder the consumer-owned binder for parameters in the fragment, or {@code null}
     *               when the fragment has no parameters to bind
     * @return this query
     */
    public DynamicQuery whenNot(final boolean condition,
                                final String sql,
                                final int multiValueSize,
                                @Nullable final StatementBinder binder) {
        return whenNot(() -> condition, sql, multiValueSize, binder);
    }

    /**
     * Appends a SQL fragment when the supplied condition evaluates to {@code false} during build
     * time.
     *
     * @param condition the condition evaluated when the query is built
     * @param sql the SQL fragment
     * @return this query
     */
    public DynamicQuery whenNot(final BooleanSupplier condition, final String sql) {
        requireNonNull(condition, "condition");
        return when(() -> !condition.getAsBoolean(), sql);
    }

    /**
     * Appends a SQL fragment with an optional parameter-binding callback when the supplied
     * condition evaluates to {@code false} during build time.
     *
     * @param condition the condition evaluated when the query is built
     * @param sql the SQL fragment
     * @param binder the consumer-owned binder for parameters in the fragment, or {@code null}
     *               when the fragment has no parameters to bind
     * @return this query
     */
    public DynamicQuery whenNot(final BooleanSupplier condition,
                                final String sql,
                                @Nullable final StatementBinder binder) {
        requireNonNull(condition, "condition");
        return when(() -> !condition.getAsBoolean(), sql, binder);
    }

    /**
     * Appends a SQL fragment containing a multi-value named parameter when the supplied condition
     * evaluates to {@code false} during build time.
     *
     * @param condition the condition evaluated when the query is built
     * @param sql the SQL fragment
     * @param multiValueSize the size used for every {@code :name++:} parameter in the fragment
     * @return this query
     */
    public DynamicQuery whenNot(final BooleanSupplier condition,
                                final String sql,
                                final int multiValueSize) {
        return whenNot(condition, sql, multiValueSize, null);
    }

    /**
     * Appends a SQL fragment containing a multi-value named parameter with an optional
     * parameter-binding callback when the supplied condition evaluates to {@code false} during
     * build time.
     *
     * @param condition the condition evaluated when the query is built
     * @param sql the SQL fragment
     * @param multiValueSize the size used for every {@code :name++:} parameter in the fragment
     * @param binder the consumer-owned binder for parameters in the fragment, or {@code null}
     *               when the fragment has no parameters to bind
     * @return this query
     */
    public DynamicQuery whenNot(final BooleanSupplier condition,
                                final String sql,
                                final int multiValueSize,
                                @Nullable final StatementBinder binder) {
        requireNonNull(condition, "condition");
        return when(
                () -> !condition.getAsBoolean(),
                sql,
                multiValueSize,
                binder
        );
    }

    /**
     * Evaluates the registered conditions and resolves named parameters into the final SQL.
     * <p>
     * The returned {@link BuiltQuery} captures the included fragments so that binding remains
     * synchronized with the SQL, even if later state changes affect the registered conditions.
     * </p>
     *
     * @return the resolved SQL and its binding callbacks
     * @throws IllegalArgumentException if a {@code :name++:} parameter is present in a fragment
     *                                  without a supplied size, or if a supplied size is negative
     */
    public BuiltQuery build() {
        final var sql = new StringBuilder();
        final var binders = new ArrayList<StatementBinder>();

        for (final var fragment : fragments) {
            if (fragment.condition().getAsBoolean()) {
                final var fragmentSql = isNull(fragment.multiValueSize())
                        ? NamedParameterResolver.resolve(fragment.sql())
                        : NamedParameterResolver.resolve(
                                fragment.sql(),
                                fragment.multiValueSize()
                        );
                sql.append(fragmentSql);
                if (nonNull(fragment.binder())) {
                    binders.add(fragment.binder());
                }
            }
        }

        return new BuiltQuery(sql.toString(), binders);
    }

    private DynamicQuery addFragment(final BooleanSupplier condition,
                                     final String sql,
                                     @Nullable final StatementBinder binder,
                                     @Nullable final Integer multiValueSize) {
        requireNonNull(condition, "condition");
        fragments.add(new Fragment(
                condition,
                requireNonNull(sql, "sql"),
                binder,
                multiValueSize
        ));
        return this;
    }

    private static int requireNonNegativeSize(final int size) {
        if (size < 0) {
            throw new IllegalArgumentException(
                    "Multi-value size must be non-negative: " + size
            );
        }
        return size;
    }

    /**
     * Snapshot of resolved SQL and the consumer-owned binding callbacks for the fragments included
     * in that SQL.
     */
    public static final class BuiltQuery {

        private final String sql;
        private final List<StatementBinder> binders;

        private BuiltQuery(final String sql, final List<StatementBinder> binders) {
            this.sql = sql;
            this.binders = List.copyOf(binders);
        }

        /**
         * Returns the resolved SQL with JDBC {@code ?} placeholders.
         *
         * @return the resolved SQL
         */
        public String sql() {
            return sql;
        }

        /**
         * Invokes the binding callbacks for the fragments included in this built query.
         * <p>
         * The caller must create the {@link PreparedStatement} from {@link #sql()} before calling
         * this method. The supplied statement is not closed or replaced.
         * </p>
         *
         * @param statement the caller-prepared statement to bind
         * @return the same supplied statement
         * @throws SQLException if a binding callback fails
         */
        public PreparedStatement bind(final PreparedStatement statement) throws SQLException {
            requireNonNull(statement, "statement");
            for (final var binder : binders) {
                binder.bind(statement);
            }
            return statement;
        }
    }

    /**
     * Consumer-owned callback that configures parameters on a prepared statement.
     */
    @FunctionalInterface
    public interface StatementBinder {

        /**
         * Binds parameters on the supplied prepared statement.
         *
         * @param statement the prepared statement
         * @throws SQLException if JDBC binding fails
         */
        void bind(PreparedStatement statement) throws SQLException;
    }

    private record Fragment(
            BooleanSupplier condition,
            String sql,
            @Nullable StatementBinder binder,
            @Nullable Integer multiValueSize
    ) {
    }

}

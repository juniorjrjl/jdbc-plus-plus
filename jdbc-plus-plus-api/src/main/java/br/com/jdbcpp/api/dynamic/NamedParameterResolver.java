package br.com.jdbcpp.api.dynamic;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.IntSupplier;

import static java.util.Objects.isNull;

/**
 * Resolves JDBC++ named parameters in a SQL query into JDBC placeholders.
 * <p>
 * The resolver understands the existing statement parameter conventions:
 * </p>
 * <ul>
 *     <li>{@code :name:} resolves to a single {@code ?} placeholder.</li>
 *     <li>{@code :name++:} resolves to a parenthesized comma-separated list of {@code ?}
 *     placeholders. The number of placeholders is provided by the caller.</li>
 * </ul>
 */
public final class NamedParameterResolver {

    private NamedParameterResolver() {
    }

    /**
     * Resolves named parameters in a SQL query that contains no {@code :name++:} parameters.
     *
     * @param query the SQL query containing named parameters
     * @return the SQL query with named parameters replaced by JDBC {@code ?} placeholders
     * @throws IllegalArgumentException if the query contains a {@code :name++:} parameter
     */
    public static String resolve(final String query) {
        return resolve(query, name -> {
            throw new IllegalArgumentException(
                    "No size provided for multi-value parameter: " + name
            );
        });
    }

    /**
     * Resolves named parameters in the supplied SQL query using the same size for every
     * {@code :name++:} parameter in that query.
     *
     * @param query the SQL query containing named parameters
     * @param multiValueSize the number of values represented by each {@code :name++:} parameter
     * @return the SQL query with named parameters replaced by JDBC {@code ?} placeholders
     * @throws IllegalArgumentException if {@code multiValueSize} is negative
     */
    public static String resolve(final String query, final int multiValueSize) {
        if (multiValueSize < 0) {
            throw new IllegalArgumentException(
                    "Multi-value size must be non-negative: " + multiValueSize
            );
        }
        return resolve(query, name -> multiValueSize);
    }

    /**
     * Resolves named parameters in the supplied SQL query using per-name count suppliers for
     * {@code :name++:} parameters.
     *
     * @param query the SQL query containing named parameters
     * @param parameterCounts the count suppliers for {@code :name++:} parameters, keyed by
     *                        parameter name
     * @return the SQL query with named parameters replaced by JDBC {@code ?} placeholders
     * @throws IllegalArgumentException if a {@code :name++:} parameter has no count supplier or a
     *                                  count supplier returns a negative count
     */
    public static String resolve(final String query,
                                 final Map<String, IntSupplier> parameterCounts) {
        Objects.requireNonNull(parameterCounts, "parameterCounts");
        return resolve(query, name -> resolveCount(name, parameterCounts));
    }

    private static String resolve(final String query,
                                  final Function<String, Integer> countResolver) {
        Objects.requireNonNull(query, "query");
        Objects.requireNonNull(countResolver, "countResolver");

        final var sql = new StringBuilder(query.length());
        final var resolvedCounts = new HashMap<String, Integer>();
        var index = 0;

        while (index < query.length()) {
            if (query.charAt(index) != ':') {
                sql.append(query.charAt(index++));
                continue;
            }

            var nameEnd = index + 1;
            while (nameEnd < query.length() && isParameterNameChar(query.charAt(nameEnd))) {
                nameEnd++;
            }

            if (nameEnd == index + 1) {
                sql.append(query.charAt(index++));
                continue;
            }

            final var name = query.substring(index + 1, nameEnd);
            final boolean many = query.startsWith("++:", nameEnd);
            final boolean simple = !many && nameEnd < query.length()
                    && query.charAt(nameEnd) == ':';

            if (!many && !simple) {
                sql.append(query, index, nameEnd);
                index = nameEnd;
                continue;
            }

            if (many) {
                final var count = resolvedCounts.computeIfAbsent(name, countResolver);
                if (count < 0) {
                    throw new IllegalArgumentException(
                            "Multi-value size must be non-negative for parameter "
                                    + name + ": " + count
                    );
                }
                sql.append('(');
                for (var placeholder = 0; placeholder < count; placeholder++) {
                    if (placeholder > 0) {
                        sql.append(", ");
                    }
                    sql.append('?');
                }
                sql.append(')');
            } else {
                sql.append('?');
            }

            index = nameEnd + (many ? 3 : 1);
        }

        return sql.toString();
    }

    private static int resolveCount(final String name,
                                    final Map<String, IntSupplier> parameterCounts) {
        final var countSupplier = parameterCounts.get(name);
        if (isNull(countSupplier)) {
            throw new IllegalArgumentException(
                    "No size provided for multi-value parameter: " + name
            );
        }
        return countSupplier.getAsInt();
    }

    private static boolean isParameterNameChar(final char value) {
        return (value >= 'a' && value <= 'z')
                || (value >= 'A' && value <= 'Z')
                || (value >= '0' && value <= '9')
                || value == '_';
    }

}

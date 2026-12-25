package br.com.jdbcpp.api.method.customize;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.SOURCE;

/**
 * Delegates complete mapping of a {@link java.sql.ResultSet} row to a custom DAO method.
 * <p>
 * The referenced method is invoked by the generated implementation once per returned row,
 * with the result set cursor positioned on the current row. The method must read any required
 * columns, build and populate the result object, and return it. It must not advance the cursor
 * (must not call {@code next()}) and must not close the result set, since the generated
 * implementation owns the result set lifecycle.
 * </p>
 * <p>
 * The referenced method must be declared in the DAO type or one of its supertypes as a
 * concrete instance method that is {@code public} or {@code protected}, or package-private when
 * declared in the same package as the DAO type. Static, private and abstract methods are not
 * supported. Thus an interface DAO can reference a {@code default} method, and an abstract class
 * DAO can reference a concrete {@code public}/{@code protected} (or same-package
 * package-private) method.
 * </p>
 * <p>
 * The referenced method must accept exactly one {@link java.sql.ResultSet} parameter and may
 * declare {@code throws java.sql.SQLException} or unchecked exceptions only.
 * </p>
 * <p>
 * Return type compatibility:
 * </p>
 * <ul>
 * <li>For a single object or scalar query result, the method must return a type assignable to
 * the DAO method return type.</li>
 * <li>For an {@link java.util.Optional} or collection query result, the method must return a
 * type assignable to the element type.</li>
 * </ul>
 * <p>
 * This annotation bypasses the built-in column mapping strategies, so
 * {@link br.com.jdbcpp.api.method.read.ResultBuildStrategy} and
 * {@link br.com.jdbcpp.api.output.PropStrategy} are not used for the annotated method.
 * It must not be combined with {@link ColumnMapRange} or {@link ResultSetMap} on the same
 * method.
 * </p>
 */
@Retention(SOURCE)
@Target(METHOD)
public @interface FullColumnMap {

    /**
     * Name of the DAO method that maps the current result set row to the query result element.
     *
     * @return the name of the custom mapping method
     */
    String value();
}

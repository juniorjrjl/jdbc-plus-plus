package br.com.jdbcpp.api.method.read;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.SOURCE;

/**
 * Marks methods that should implement read query logic.
 * <p>
 * Return type rules:
 * </p>
 * <ul>
 * <li>A single class instance or a single simple scalar value (primitives, wrappers,
 * {@code String}, {@code BigDecimal}, {@code BigInteger}, {@code java.util.Date}, {@code UUID},
 * temporal types, or enums); scalar values are read from result-set column 1</li>
 * <li>A collection of class instances or simple scalar values (e.g., {@code List}, {@code Set})</li>
 * <li>An {@link java.util.Optional} of a class instance or simple scalar value</li>
 * </ul>
 */
@Retention(SOURCE)
@Target(METHOD)
public @interface Query {

    /**
     * The SQL select statement to execute, or the default empty string when the statement is
     * supplied by {@link #statementFactory()}.
     * <p>
     * A non-blank value declares the SQL and must contain named parameters inside {@code ::}
     * for simple parameters (e.g., {@code :id:}). Parameters that will receive multiple values
     * should be mapped inside {@code :++:} (e.g., {@code :ids++:}). A non-blank value cannot be
     * combined with a non-blank {@link #statementFactory()}.
     * </p>
     * <p>
     * When left at the default empty string, no SQL is declared through this attribute and a
     * non-blank {@link #statementFactory()} must supply the prepared statement instead.
     * </p>
     *
     * @return the SQL select statement with named parameters, or the default empty string when
     *         the statement is supplied by {@link #statementFactory()}
     */
    String value() default "";

    /**
     * Name of a DAO method that creates and binds the {@link java.sql.PreparedStatement} to
     * execute.
     * <p>
     * When this attribute is non-blank, {@link #value()} must be left at its default empty
     * string. The generated implementation opens the connection and invokes the named method
     * instead of preparing a statement from {@link #value()} or applying generated parameter
     * binding. The returned statement is used for the normal query execution and result-mapping
     * flow.
     * </p>
     * <p>
     * The referenced method must be declared in the DAO type or one of its supertypes as a
     * concrete instance method that is {@code public} or {@code protected}, or package-private
     * when declared in the same package as the DAO type. Static, private and abstract methods are
     * not supported. Thus an interface DAO can reference a {@code default} method, and an
     * abstract class DAO can reference a concrete {@code public}/{@code protected} (or
     * same-package package-private) method.
     * </p>
     * <p>
     * The referenced method must accept the same parameters as the annotated method, in the same
     * order, followed by a {@link java.sql.Connection} as its last parameter, and must return
     * {@link java.sql.PreparedStatement}. It may declare {@code throws java.sql.SQLException}
     * or unchecked exceptions only. The returned statement must be non-null, prepared and fully
     * bound by the method, and must not be closed. If the method returns {@code null}, the
     * generated implementation throws {@link NullPointerException} before executing the
     * statement.
     * </p>
     * <p>
     * The generated implementation owns the connection and the returned statement lifecycle and
     * closes both. The factory method must not close the supplied connection.
     * </p>
     *
     * @return the name of the statement factory method, or the default empty string when SQL is
     *         declared through {@link #value()}
     */
    String statementFactory() default "";

    /**
     * Used to customize Exception thrown by method
     * */
    Class<? extends RuntimeException> packException() default None.class;

    final class None extends RuntimeException {}

}

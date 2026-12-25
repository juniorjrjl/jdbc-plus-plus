package br.com.jdbcpp.api.method.write;

import br.com.jdbcpp.api.JDBCITypeConverterEnum;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static br.com.jdbcpp.api.method.write.CommandType.INSERT;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.SOURCE;

/**
 * Marks methods that should implement write command logic.
 */
@Retention(SOURCE)
@Target(METHOD)
public @interface Command {

    /**
     * The SQL statement to execute, or the default empty string when the statement is supplied
     * by {@link #statementFactory()}.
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
     * @return the SQL statement with named parameters, or the default empty string when the
     *         statement is supplied by {@link #statementFactory()}
     */
    String value() default "";

    /**
     * Name of a DAO method that creates and binds the {@link java.sql.PreparedStatement} to
     * execute.
     * <p>
     * When this attribute is non-blank, {@link #value()} must be left at its default empty
     * string. The generated implementation opens the connection and invokes the named method
     * instead of preparing a statement from {@link #value()} or applying generated parameter
     * binding. The returned statement is used for the normal command execution flow.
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
     * closes both. The factory method must not close the supplied connection. For commands that
     * use generated keys, the factory method is responsible for preparing the statement with
     * the corresponding generated-key options.
     * </p>
     *
     * @return the name of the statement factory method, or the default empty string when SQL is
     *         declared through {@link #value()}
     */
    String statementFactory() default "";

    /**
     * The type of write operation to perform.
     * <p>
     * Determines the operation type using values from the {@link CommandType} enum.
     * </p>
     * <p>
     * Return type rules by command type:
     * </p>
     * <ul>
     * <li>{@link CommandType#INSERT}: {@code void}, the inserted value (same type as the parameter),
     * or {@code int}/{@code long} for rows affected when {@link #returnRowsAffected()} is {@code true}</li>
     * <li>{@link CommandType#UPDATE}: same rules as INSERT</li>
     * <li>{@link CommandType#DELETE}: {@code void} or {@code int}/{@code long} for rows affected
     * when {@link #returnRowsAffected()} is {@code true}</li>
     * </ul>
     *
     * @return the command type
     */
    CommandType commandType() default INSERT;

    /**
     * Whether the method should return the number of rows affected by the operation.
     * When this option is enabled the method must return int or long.
     * @return {@code true} if the method should return rows affected, {@code false} otherwise
     */
    boolean returnRowsAffected() default false;

    /**
     * The name of the auto-generated primary key column
     * (only INSERT operations and methods with PK type return).
     * note: PostgreSQL work only with name configuration
     * @return the name of the auto-generated primary key column
     */
    String[] returnedDataNameOrIndex() default {};

    /**
     * Used to customize Exception thrown by method
     * */
    Class<? extends RuntimeException> packException() default None.class;

    /**
     * Overrides the JDBC getter used to read the generated-key column for INSERT methods that
     * directly return a generated-key value.
     * <p>
     * The selected {@link JDBCITypeConverterEnum} constant's type string selects the
     * {@link java.sql.ResultSet} getter instead of the method's declared return type (for example
     * {@code STRING} reads the key with {@code getString(1)}).
     * {@link JDBCITypeConverterEnum#NONE} (the default) uses the declared return type. The
     * processor does not validate that the getter result is assignable to the declared return
     * type; an incompatible combination fails when the generated source is compiled.
     * </p>
     * <p>
     * Ignored when {@link br.com.jdbcpp.api.method.customize.FullColumnMap} or
     * {@link br.com.jdbcpp.api.method.customize.ResultSetMap} handles the generated key.
     * </p>
     *
     * @return the enum constant selecting the JDBC getter, or {@link JDBCITypeConverterEnum#NONE}
     */
    JDBCITypeConverterEnum typeCustomize() default JDBCITypeConverterEnum.NONE;


    final class None extends RuntimeException {}

}

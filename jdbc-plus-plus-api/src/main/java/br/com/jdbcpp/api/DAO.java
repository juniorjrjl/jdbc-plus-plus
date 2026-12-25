package br.com.jdbcpp.api;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.SOURCE;

/**
 * Marks interfaces or abstract classes to be processed for DAO generation to create a DAO implementation.
 * <p>
 * An interface DAO needs no {@link javax.sql.DataSource} member or constructor; the generated
 * implementation obtains the data source through its own public constructor.
 * </p>
 * <p>
 * When applied to an abstract class, the class must be declared {@code abstract}, must declare a
 * {@code protected final} field whose type is exactly {@link javax.sql.DataSource}, and must have
 * a {@code public} or {@code protected} constructor that accepts a
 * {@link javax.sql.DataSource} parameter. The generated implementation mirrors the parameters of
 * the matching constructor. Declaring a single constructor is recommended; if multiple matching
 * constructors are declared, the processor uses a matching one.
 * </p>
 */
@Retention(SOURCE)
@Target(TYPE)
public @interface DAO {
}

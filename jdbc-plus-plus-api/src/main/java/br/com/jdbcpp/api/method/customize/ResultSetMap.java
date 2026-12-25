package br.com.jdbcpp.api.method.customize;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.SOURCE;

/**
 * Delegates generated-key {@link java.sql.ResultSet} mapping of a write command to a custom DAO
 * method.
 * <p>
 * The generated implementation invokes the referenced method as
 * {@code mapperName(generatedKeys, 1)} after {@code generatedKeys.next()} returns {@code true}
 * and returns the mapper result directly from the DAO method. The second argument is the 1-based
 * generated-key column position, currently fixed to {@code 1}.
 * </p>
 * <p>
 * The mapper method must accept a {@link java.sql.ResultSet} and an {@code int} column position
 * and return a value assignable to the DAO method's declared return type. The mapper must read
 * from the current row and must not advance or close the result set; the generated implementation
 * owns and closes it. The processor does not validate the mapper signature at processing time;
 * an absent method or mismatched signature fails when the generated source is compiled.
 * </p>
 */
@Retention(SOURCE)
@Target(METHOD)
public @interface ResultSetMap {

    /**
     * Name of the DAO method invoked with the generated-key {@link java.sql.ResultSet} and the
     * 1-based generated-key column position (currently {@code 1}).
     *
     * @return the name of the custom generated-key mapper method
     */
    String value();

}

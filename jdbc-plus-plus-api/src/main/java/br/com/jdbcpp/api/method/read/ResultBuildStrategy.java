package br.com.jdbcpp.api.method.read;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.util.Collection;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.SOURCE;

/**
 * Configures how query results should be built.
 * <p>
 * Determines whether class instances are created via constructor or setter methods,
 * via a static factory method, or whether the result is a simple value. Also specifies the
 * collection implementation to use when the method return type is a collection interface.
 * </p>
 */
@Retention(SOURCE)
@Target(METHOD)
public @interface ResultBuildStrategy {

    /**
     * Selects how query results are built.
     *
     * @return the selected result build strategy
     */
    ResultBuildStrategyType value();

    /**
     * Name of the static factory method used when {@link #value()} is
     * {@link ResultBuildStrategyType#STATIC_FACTORY}.
     * <p>
     * The factory method must be declared on the result class as a {@code public static} method
     * with at least one parameter and must return the result type or a type assignable to it.
     * Exactly one method with the configured name must exist. Factory parameters are mapped from
     * result-set columns by position, starting at column {@code 1}, in the same way as constructor
     * parameters; {@link br.com.jdbcpp.api.output.PropStrategy#typeCustomize()} may be applied to
     * factory parameters to override the result-set getter.
     * </p>
     * <p>
     * Required when {@link #value()} is {@link ResultBuildStrategyType#STATIC_FACTORY}; blank
     * values are rejected during annotation processing. Ignored for other strategies.
     * </p>
     *
     * @return the static factory method name, or an empty string when not configured
     */
    String factoryMethod() default "";

    /**
     * The concrete collection implementation to instantiate when the method return type is a
     * collection type.
     * <p>
     * Optional. When omitted (or left at the default {@code Collection.class}), the generator uses
     * the declared type when it is a concrete collection, or defaults to {@code ArrayList} for
     * {@code List}/{@code Collection} and {@code HashSet} for {@code Set}. Supplying a concrete
     * collection class such as {@code LinkedList.class} or {@code LinkedHashSet.class} makes the
     * generated code instantiate that implementation.
     * </p>
     *
     * @return the concrete collection implementation class
     */
    Class<? extends Collection> collectionImplementationResult() default  Collection.class;

}

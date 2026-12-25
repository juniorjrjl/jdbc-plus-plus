package br.com.jdbcpp.api.method.read;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.util.Collection;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.SOURCE;

/**
 * Configures how query results should be built.
 * <p>
 * Determines whether class properties are populated via constructor or setter methods,
 * or if the result is a simple value. Also specifies the collection implementation
 * to use when the method return type is a collection interface.
 * </p>
 */
@Retention(SOURCE)
@Target(METHOD)
public @interface ResultBuildStrategy {

    ResultBuildStrategyType value();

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

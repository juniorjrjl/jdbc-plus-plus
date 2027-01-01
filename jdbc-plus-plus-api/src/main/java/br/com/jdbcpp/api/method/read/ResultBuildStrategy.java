package br.com.jdbcpp.api.method.read;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.util.Collection;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.SOURCE;

/**
 * Configures how query results should be built.
 * <p>
 * Determines whether class instances are created via constructor, setter methods, a builder API,
 * or a static factory method, or whether the result is a simple value. Also specifies the
 * collection implementation to use when the method return type is a collection interface.
 * </p>
 * <p>
 * {@link ResultBuildStrategyType#STATIC_FACTORY} and {@link ResultBuildStrategyType#BUILDER}
 * are explicit opt-in strategies. Both override the default constructor mapping of records.
 * Builder method conventions are configured with {@link #builderFactoryMethod()},
 * {@link #builderSetterPrefix()}, {@link #builderSetterSuffix()}, and
 * {@link #builderTerminalMethod()}.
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
     * Name of the static factory method on the result class used to obtain a builder when
     * {@link #value()} is {@link ResultBuildStrategyType#BUILDER}.
     * <p>
     * Exactly one method with the configured name must be declared on the result class. It must
     * be {@code public static}, non-abstract, have no parameters, and return the builder type.
     * Generic factory methods are supported when they declare the same number and order of type
     * parameters as the parameterized result type; generated code supplies explicit type
     * arguments. Defaults to {@code "builder"}. Blank values are rejected during annotation
     * processing. Ignored for other strategies.
     * </p>
     *
     * @return the builder factory method name, or {@code "builder"} by default
     */
    String builderFactoryMethod() default "builder";

    /**
     * Prefix used to derive builder setter method names when {@link #value()} is
     * {@link ResultBuildStrategyType#BUILDER}.
     * <p>
     * The default builder setter method name for a target property is derived as follows: when
     * the prefix is non-empty, it is
     * {@code prefix + capitalize(propertyName) + suffix}; when the prefix is empty, it is
     * {@code propertyName + suffix}. An empty prefix and empty suffix produce the property name
     * itself (for example {@code name}); a prefix {@code "with"} produces {@code withName}; and a
     * suffix {@code "Value"} produces {@code nameValue}.
     * </p>
     * <p>
     * A non-blank {@link br.com.jdbcpp.api.output.PropStrategy#value()} on the builder field
     * overrides this convention and specifies the exact builder setter method name. Defaults to
     * an empty string. Ignored for other strategies.
     * </p>
     *
     * @return the builder setter method prefix, or an empty string by default
     */
    String builderSetterPrefix() default "";

    /**
     * Suffix appended to the derived builder setter method name when {@link #value()} is
     * {@link ResultBuildStrategyType#BUILDER}.
     * <p>
     * The default builder setter method name for a target property uses the same formula as
     * {@link #builderSetterPrefix()}: {@code prefix + capitalize(propertyName) + suffix} when the
     * prefix is non-empty, or {@code propertyName + suffix} when the prefix is empty. For
     * example, an empty prefix and a suffix {@code "Value"} produce {@code nameValue}. Defaults
     * to an empty string. Ignored for other strategies.
     * </p>
     *
     * @return the builder setter method suffix, or an empty string by default
     */
    String builderSetterSuffix() default "";

    /**
     * Name of the terminal builder method that returns the result object when {@link #value()} is
     * {@link ResultBuildStrategyType#BUILDER}.
     * <p>
     * Exactly one valid method with the configured name must exist on the builder type. It must
     * be a {@code public} instance method with no parameters, be non-abstract, and return the
     * result type or a type assignable to it. Defaults to {@code "build"}. Blank values are
     * rejected during annotation processing. Ignored for other strategies.
     * </p>
     *
     * @return the builder terminal method name, or {@code "build"} by default
     */
    String builderTerminalMethod() default "build";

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

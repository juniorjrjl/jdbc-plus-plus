package br.com.jdbcpp.api.method.read;

/**
 * Strategy for building query result objects.
 * <p>
 * Used in {@link ResultBuildStrategy} to determine how class instances are created and populated
 * from the query result set.
 * </p>
 */
public enum ResultBuildStrategyType {

    /** Populates class properties using the constructor */
    CONSTRUCTOR,

    /** Populates class properties using setter methods */
    SETTER,

    /** Returns a simple value (not a class instance) */
    SIMPLE_RESULT,

    /**
     * Creates the result using a named static factory method declared on the result class.
     * <p>
     * The factory method name is configured with {@link ResultBuildStrategy#factoryMethod()}.
     * It must be {@code public static}, have at least one parameter, and return the result type
     * or a type assignable to it. Exactly one method with the configured name must exist. Factory
     * parameters are mapped from result-set columns by position, starting at column {@code 1},
     * in the same way as constructor parameters.
     * </p>
     */
    STATIC_FACTORY,

    /**
     * Creates the result using a builder API exposed through the result class.
     * <p>
     * The builder is obtained through a static factory method on the result class, populated with
     * one fluent setter method per mapped property, and completed through a terminal method that
     * returns the result type. The method names are configured with
     * {@link ResultBuildStrategy#builderFactoryMethod()},
     * {@link ResultBuildStrategy#builderSetterPrefix()},
     * {@link ResultBuildStrategy#builderSetterSuffix()}, and
     * {@link ResultBuildStrategy#builderTerminalMethod()}.
     * </p>
     * <p>
     * The strategy uses the Java compiler model and does not depend on a specific builder
     * implementation or code-generation library. Properties are taken from the declared
     * non-static instance fields of the builder type. Result-class fields are not inspected.
     * {@link br.com.jdbcpp.api.output.PropStrategy} customizes those builder fields, but the
     * annotation is optional for a builder. Builder fields do not need to correspond to
     * result-class fields; internal builder fields that should not be mapped must be annotated
     * with {@code ignore = true}.
     * </p>
     */
    BUILDER
}

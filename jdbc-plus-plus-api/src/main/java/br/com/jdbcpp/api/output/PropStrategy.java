package br.com.jdbcpp.api.output;

import br.com.jdbcpp.api.JDBCITypeConverterEnum;
import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.SOURCE;

/**
 * Maps class properties to result set columns for read operations.
 * <p>
 * Used to configure how properties in the result class should be populated from the query result set.
 * Can be applied to method parameters, fields in the result class for setter mapping, or fields in
 * the builder class for builder mapping.
 * </p>
 * <p>
 * For {@link ResultBuildStrategyType#SETTER}, every declared field of the result class must be
 * annotated. For {@link ResultBuildStrategyType#BUILDER}, the annotation is optional on declared
 * fields of the builder class and customizes the derived builder property mapping when present;
 * result-class fields are not inspected for builder mapping. Constructor and static-factory
 * mapping use parameter annotations only for getter customization.
 * </p>
 */
@Target({PARAMETER, FIELD})
@Retention(SOURCE)
public @interface PropStrategy {

    /**
     * The name of a custom setter method to use for setting this property.
     * <p>
     * When using {@link ResultBuildStrategyType#SETTER},
     * this specifies the method name to invoke instead of the standard JavaBean setter.
     * For example, specifying {@code "changeId"} invokes {@code changeId(mappedValue)}
     * with the mapped result-set value instead of the default {@code setId(mappedValue)}
     * method.
     * </p>
     * <p>
     * When using {@link ResultBuildStrategyType#BUILDER} on a builder field, this specifies the
     * exact builder setter method name for that field, overriding the prefix/suffix convention
     * configured by {@link br.com.jdbcpp.api.method.read.ResultBuildStrategy}.
     * </p>
     *
     * @return the custom setter or builder setter method name, or empty string to use the
     *         default convention
     */
    String value() default "";

    /**
     * The index of the column in the result set.
     * <p>
     * Used when the column should be identified by index instead of name.
     * Default is {@code -1} to indicate that column name should be used instead.
     * </p>
     *
     * @return the result set column index, or {@code -1} to use column name
     */
    int resultSetIndex() default -1;

    /**
     * Whether to ignore this property when building the result.
     *
     * @return {@code true} to ignore this property, {@code false} otherwise
     */
    boolean ignore() default false;

    /**
     * Overrides the JDBC {@link java.sql.ResultSet} getter used when reading this property.
     * <p>
     * The selected {@link JDBCITypeConverterEnum} constant's
     * {@link JDBCITypeConverterEnum#getType() type string} selects the generated getter (for
     * example {@code STRING} generates {@code getString(...)}) instead of the declared result
     * field, builder field, constructor parameter, or factory parameter type. Applies to setter,
     * builder, constructor, and static-factory result mapping.
     * {@link JDBCITypeConverterEnum#NONE} (the default) keeps the getter selected from the
     * declared Java type.
     * </p>
     * <p>
     * The processor does not validate that the value returned by the selected getter is assignable
     * to the setter, builder setter, constructor, or factory parameter; an incompatible
     * combination fails when the generated source is compiled.
     * </p>
     *
     * @return the enum constant selecting the JDBC getter, or {@link JDBCITypeConverterEnum#NONE}
     */
    JDBCITypeConverterEnum typeCustomize() default JDBCITypeConverterEnum.NONE;

}

package br.com.jdbcpp.api.method.customize;

import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.SOURCE;

/**
 * Replaces a contiguous range of read result mapping positions with calls to a custom DAO mapper
 * method.
 * <p>
 * The mapper method receives the current {@link java.sql.ResultSet} and the 1-based mapping
 * position to read, and returns the value expected at that result position. It is called once for
 * each position in the inclusive range from {@link #start()} to {@link #end()}.
 * </p>
 */
@Repeatable(ColumnMapRanges.class)
@Retention(SOURCE)
@Target(METHOD)
public @interface ColumnMapRange {

    /**
     * Name of the DAO mapper method called for each covered result mapping position. The method
     * must receive a {@link java.sql.ResultSet} and a 1-based mapping position and return the value
     * expected at that position.
     */
    String value();

    /**
     * Inclusive 1-based result mapping position start.
     */
    int start();

    /**
     * Inclusive 1-based result mapping position end.
     */
    int end();


}

package br.com.jdbcpp.processor.util;

import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class JDBCUtilTest {

    private static Stream<Arguments> shouldGetPrepareStatementSetter() {
        return Stream.of(
                Arguments.of(int.class, "ps.setInt(1, fieldName)"),
                Arguments.of(long.class, "ps.setLong(1, fieldName)"),
                Arguments.of(double.class, "ps.setDouble(1, fieldName)"),
                Arguments.of(float.class, "ps.setFloat(1, fieldName)"),
                Arguments.of(boolean.class, "ps.setBoolean(1, fieldName)"),
                Arguments.of(short.class, "ps.setShort(1, fieldName)"),
                Arguments.of(byte.class, "ps.setByte(1, fieldName)"),
                Arguments.of(String.class, "ps.setString(1, fieldName)"),
                Arguments.of(BigDecimal.class, "ps.setBigDecimal(1, fieldName)"),
                Arguments.of(Date.class, "ps.setDate(1, fieldName)"),
                Arguments.of(Time.class, "ps.setTime(1, fieldName)"),
                Arguments.of(Timestamp.class, "ps.setTimestamp(1, fieldName)"),
                Arguments.of(byte[].class, "ps.setBytes(1, fieldName)"),
                Arguments.of(UUID.class, "ps.setObject(1, fieldName)")
        );
    }

    @ParameterizedTest
    @MethodSource
    void shouldGetPrepareStatementSetter(final Class<?> type, final String expected) {
        final var result = JDBCUtil.getPrepareStatementSetter(
                "fieldName",
                TypeName.get(type),
                "ps",
                "1"
        );
        assertThat(result).isEqualTo(expected);
    }

    @Test
    void shouldUseCustomTypeForPrepareStatementSetter() {
        final var result = JDBCUtil.getPrepareStatementSetter(
                "fieldName",
                "long",
                TypeName.get(Long.class),
                "ps",
                "1"
        );
        assertThat(result).isEqualTo("ps.setLong(1, fieldName)");
    }

    @Test
    void shouldUseCustomTypeForResultSetGetter() {
        final var builder = MethodSpec.methodBuilder("testMethod");
        final var result = JDBCUtil.getResultSetGetter(
                "long",
                TypeName.get(String.class),
                "\"column\"",
                "rs",
                "fieldName",
                true,
                builder
        );
        assertThat(result).isEqualTo("rsFieldName");
        assertThat(builder.build().toString())
                .contains("final var rsFieldName = rs.getLong(\"column\");");
    }

    private static Stream<Arguments> resultSetGetterArguments(final String expectedVarName) {
        return Stream.of(
                Arguments.of(int.class, expectedVarName, "rs.getInt(\"column\")"),
                Arguments.of(Integer.class, expectedVarName, "rs.getInt(\"column\")"),
                Arguments.of(long.class, expectedVarName, "rs.getLong(\"column\")"),
                Arguments.of(Long.class, expectedVarName, "rs.getLong(\"column\")"),
                Arguments.of(double.class, expectedVarName, "rs.getDouble(\"column\")"),
                Arguments.of(Double.class, expectedVarName, "rs.getDouble(\"column\")"),
                Arguments.of(float.class, expectedVarName, "rs.getFloat(\"column\")"),
                Arguments.of(Float.class, expectedVarName, "rs.getFloat(\"column\")"),
                Arguments.of(boolean.class, expectedVarName, "rs.getBoolean(\"column\")"),
                Arguments.of(Boolean.class, expectedVarName, "rs.getBoolean(\"column\")"),
                Arguments.of(short.class, expectedVarName, "rs.getShort(\"column\")"),
                Arguments.of(Short.class, expectedVarName, "rs.getShort(\"column\")"),
                Arguments.of(byte.class, expectedVarName, "rs.getByte(\"column\")"),
                Arguments.of(Byte.class, expectedVarName, "rs.getByte(\"column\")"),
                Arguments.of(String.class, expectedVarName, "rs.getString(\"column\")"),
                Arguments.of(BigDecimal.class, expectedVarName, "rs.getBigDecimal(\"column\")"),
                Arguments.of(Date.class, expectedVarName, "rs.getDate(\"column\")"),
                Arguments.of(Time.class, expectedVarName, "rs.getTime(\"column\")"),
                Arguments.of(Timestamp.class, expectedVarName, "rs.getTimestamp(\"column\")"),
                Arguments.of(byte[].class, expectedVarName, "rs.getBytes(\"column\")"),
                Arguments.of(UUID.class, expectedVarName, "rs.getObject(\"column\", java.util.UUID.class)")
        );
    }

    private static Stream<Arguments> shouldGetResultSetGetter() {
        return resultSetGetterArguments("rsFieldName");
    }

    @ParameterizedTest
    @MethodSource
    void shouldGetResultSetGetter(final Class<?> type,
                                  final String expectedVarName,
                                  final String expectedExpression) {
        final var builder = MethodSpec.methodBuilder("testMethod");
        final var result = JDBCUtil.getResultSetGetter(
                TypeName.get(type),
                "\"column\"",
                "rs",
                "fieldName",
                true,
                builder
        );
        assertThat(result).isEqualTo(expectedVarName);
        assertThat(builder.build().toString())
                .contains("final var " + expectedVarName + " = " + expectedExpression + ";");
    }

    private static Stream<Arguments> shouldGetResultSetGetterWithoutPrefix() {
        return resultSetGetterArguments("fieldName");
    }

    @ParameterizedTest
    @MethodSource
    void shouldGetResultSetGetterWithoutPrefix(final Class<?> type,
                                               final String expectedVarName,
                                               final String expectedExpression) {
        final var builder = MethodSpec.methodBuilder("testMethod");
        final var result = JDBCUtil.getResultSetGetter(
                TypeName.get(type),
                "\"column\"",
                "rs",
                "fieldName",
                false,
                builder
        );
        assertThat(result).isEqualTo(expectedVarName);
        assertThat(builder.build().toString())
                .contains("final var " + expectedVarName + " = " + expectedExpression + ";");
    }

}

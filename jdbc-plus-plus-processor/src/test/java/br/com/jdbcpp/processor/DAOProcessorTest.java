package br.com.jdbcpp.processor;

import com.google.testing.compile.JavaFileObjects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static com.google.testing.compile.CompilationSubject.assertThat;
import static com.google.testing.compile.Compiler.javac;

class DAOProcessorTest {

    @Test
    void shouldCompileGeneratedDaoUsingManualBuilder() {
        final var source = """
                package com.example;

                import br.com.jdbcpp.api.DAO;
                import br.com.jdbcpp.api.method.read.Query;
                import br.com.jdbcpp.api.method.read.ResultBuildStrategy;
                import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;

                class Result {
                    private Long id;
                    private String name;

                    private Result() {
                    }

                    public static Builder builder() {
                        return new Builder();
                    }

                    public static class Builder {
                        private Long id;
                        private String name;

                        public Builder id(Long id) {
                            this.id = id;
                            return this;
                        }

                        public Builder name(String name) {
                            this.name = name;
                            return this;
                        }

                        public Result build() {
                            final var result = new Result();
                            result.id = id;
                            result.name = name;
                            return result;
                        }
                    }
                }

                @DAO
                public interface ValidDAO {
                    @Query("SELECT id, name FROM results")
                    @ResultBuildStrategy(ResultBuildStrategyType.BUILDER)
                    Result find() throws java.sql.SQLException;
                }
                """;

        final var compilation = javac()
                .withProcessors(new DAOProcessor())
                .compile(JavaFileObjects.forSourceString("com.example.ValidDAO", source));

        assertThat(compilation).succeeded();
        final var generated = assertThat(compilation)
                .generatedSourceFile("com.example.ValidDAOImpl")
                .contentsAsUtf8String();
        generated.contains(".builder()");
        generated.contains(".id(rsId)");
        generated.contains(".name(rsName)");
        generated.contains(".build()");
    }

    @Test
    void shouldCompileGeneratedDaoUsingBuilderFieldAnnotations() {
        final var source = """
                package com.example;

                import br.com.jdbcpp.api.DAO;
                import br.com.jdbcpp.api.JDBCITypeConverterEnum;
                import br.com.jdbcpp.api.method.read.Query;
                import br.com.jdbcpp.api.method.read.ResultBuildStrategy;
                import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;
                import br.com.jdbcpp.api.output.PropStrategy;
                import org.jspecify.annotations.Nullable;

                class Result {
                    @PropStrategy(value = "wrongId", ignore = true)
                    private Long id;
                    private String name;

                    private Result() {
                    }

                    public static Builder builder() {
                        return new Builder();
                    }

                    public static class Builder {
                        @PropStrategy(value = "withId", resultSetIndex = 1)
                        private Long id;
                        @PropStrategy(resultSetIndex = 2, typeCustomize = JDBCITypeConverterEnum.STRING)
                        private @Nullable Object name;
                        @PropStrategy(ignore = true)
                        private String internal;

                        public Builder withId(Long id) {
                            this.id = id;
                            return this;
                        }

                        public Builder name(@Nullable Object name) {
                            this.name = name;
                            return this;
                        }

                        public Result build() {
                            final var result = new Result();
                            result.id = id;
                            result.name = name == null ? null : name.toString();
                            return result;
                        }
                    }
                }

                @DAO
                public interface ValidDAO {
                    @Query("SELECT id, name FROM results")
                    @ResultBuildStrategy(ResultBuildStrategyType.BUILDER)
                    Result find() throws java.sql.SQLException;
                }
                """;

        final var compilation = javac()
                .withProcessors(new DAOProcessor())
                .compile(JavaFileObjects.forSourceString("com.example.ValidDAO", source));

        assertThat(compilation).succeeded();
        final var generated = assertThat(compilation)
                .generatedSourceFile("com.example.ValidDAOImpl")
                .contentsAsUtf8String();
        generated.contains(".withId(");
        generated.contains("rs.getLong(1)");
        generated.contains(".name(");
        generated.contains("rs.getString(2)");
        generated.doesNotContain(".wrongId(");
        generated.doesNotContain(".internal(");
    }

    @Test
    void shouldCompileGeneratedDaoUsingGenericBuilder() {
        final var source = """
                package com.example;

                import br.com.jdbcpp.api.DAO;
                import br.com.jdbcpp.api.method.read.Query;
                import br.com.jdbcpp.api.method.read.ResultBuildStrategy;
                import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;

                class Box<T> {
                    private T value;

                    private Box() {
                    }

                    public static <T> Builder<T> builder() {
                        return new Builder<T>();
                    }

                    public static class Builder<T> {
                        private T value;

                        public Builder<T> value(T value) {
                            this.value = value;
                            return this;
                        }

                        public Box<T> build() {
                            final var box = new Box<T>();
                            box.value = value;
                            return box;
                        }
                    }
                }

                @DAO
                public interface GenericDAO {
                    @Query("SELECT value FROM boxes WHERE id = :id:")
                    @ResultBuildStrategy(ResultBuildStrategyType.BUILDER)
                    Box<String> find(String id) throws java.sql.SQLException;
                }
                """;

        final var compilation = javac()
                .withProcessors(new DAOProcessor())
                .compile(JavaFileObjects.forSourceString("com.example.GenericDAO", source));

        assertThat(compilation).succeeded();
        assertThat(compilation)
                .generatedSourceFile("com.example.GenericDAOImpl")
                .contentsAsUtf8String()
                .contains("Box.<String>builder()");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidDaoSources")
    void shouldReportValidationFailureAsCompilationError(final String scenario,
                                                         final String source,
                                                         final String expectedError) {
        final var compilation = javac()
                .withProcessors(new DAOProcessor())
                .compile(JavaFileObjects.forSourceString("com.example.InvalidDAO", source));

        assertThat(compilation).failed();
        assertThat(compilation).hadErrorContaining(expectedError);
    }

    private static Stream<Arguments> invalidDaoSources() {
        return Stream.of(
                Arguments.of(
                        "abstract DAO missing DataSource field",
                        """
                        package com.example;

                        import br.com.jdbcpp.api.DAO;
                        import br.com.jdbcpp.api.method.read.Query;

                        @DAO
                        public abstract class InvalidDAO {
                            @Query("SELECT 1")
                            public abstract Integer find();
                        }
                        """,
                        "Invalid DAO com.example.InvalidDAO: "
                                + "For DAO abstract classes a protected final field of type DataSource is required"
                ),
                Arguments.of(
                        "interface DAO without annotated methods",
                        """
                        package com.example;

                        import br.com.jdbcpp.api.DAO;

                        @DAO
                        public interface InvalidDAO {
                            Integer find();
                        }
                        """,
                        "DAO interface com.example.InvalidDAO must have at least one method annotated with @Query or @Command"
                ),
                Arguments.of(
                        "query returning void",
                        """
                        package com.example;

                        import br.com.jdbcpp.api.DAO;
                        import br.com.jdbcpp.api.method.read.Query;

                        @DAO
                        public interface InvalidDAO {
                            @Query("SELECT 1")
                            void find();
                        }
                        """,
                        "Method find is annotated with @Query but returns void"
                ),
                Arguments.of(
                        "query with missing method parameter",
                        """
                        package com.example;

                        import br.com.jdbcpp.api.DAO;
                        import br.com.jdbcpp.api.method.read.Query;

                        @DAO
                        public interface InvalidDAO {
                            @Query("SELECT id FROM categories WHERE id = :id:")
                            Integer find();
                        }
                        """,
                        "Statement params used by method find were not found in method parameters"
                ),
                Arguments.of(
                        "query with unused method parameter",
                        """
                        package com.example;

                        import br.com.jdbcpp.api.DAO;
                        import br.com.jdbcpp.api.method.read.Query;

                        @DAO
                        public interface InvalidDAO {
                            @Query("SELECT 1")
                            Integer find(long unused);
                        }
                        """,
                        "Method find has parameters not mapped to statement params"
                ),
                Arguments.of(
                        "invalid result constructor mapping",
                        """
                        package com.example;

                        import br.com.jdbcpp.api.DAO;
                        import br.com.jdbcpp.api.method.read.Query;

                        record Result() {}

                        @DAO
                        public interface InvalidDAO {
                            @Query("SELECT 1")
                            Result find();
                        }
                        """,
                        "For use constructor strategy with method find, a class com.example.Result must have a public constructor with parameters"
                ),
                Arguments.of(
                        "invalid static factory mapping",
                        """
                        package com.example;

                        import br.com.jdbcpp.api.DAO;
                        import br.com.jdbcpp.api.method.read.Query;
                        import br.com.jdbcpp.api.method.read.ResultBuildStrategy;
                        import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;

                        class Result {
                            private Result(Long id) {}
                        }

                        @DAO
                        public interface InvalidDAO {
                            @Query("SELECT 1")
                            @ResultBuildStrategy(value = ResultBuildStrategyType.STATIC_FACTORY, factoryMethod = "from")
                            Result find();
                        }
                        """,
                        "For use static factory strategy with method find, a class com.example.Result must have a public static factory method named from with parameters"
                ),
                Arguments.of(
                        "static factory mapping with blank factory method name",
                        """
                        package com.example;

                        import br.com.jdbcpp.api.DAO;
                        import br.com.jdbcpp.api.method.read.Query;
                        import br.com.jdbcpp.api.method.read.ResultBuildStrategy;
                        import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;

                        class Result {
                            private Result(Long id) {}
                        }

                        @DAO
                        public interface InvalidDAO {
                            @Query("SELECT 1")
                            @ResultBuildStrategy(ResultBuildStrategyType.STATIC_FACTORY)
                            Result find();
                        }
                        """,
                        "For use static factory strategy with method find, @ResultBuildStrategy.factoryMethod must not be blank"
                ),
                Arguments.of(
                        "invalid builder mapping",
                        """
                        package com.example;

                        import br.com.jdbcpp.api.DAO;
                        import br.com.jdbcpp.api.method.read.Query;
                        import br.com.jdbcpp.api.method.read.ResultBuildStrategy;
                        import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;

                        class Result {
                            private Long id;
                            private Result() {}
                        }

                        @DAO
                        public interface InvalidDAO {
                            @Query("SELECT 1")
                            @ResultBuildStrategy(ResultBuildStrategyType.BUILDER)
                            Result find();
                        }
                        """,
                        "For use builder strategy with method find, a class com.example.Result must have a public static builder factory method named builder"
                ),
                Arguments.of(
                        "builder mapping with blank factory method name",
                        """
                        package com.example;

                        import br.com.jdbcpp.api.DAO;
                        import br.com.jdbcpp.api.method.read.Query;
                        import br.com.jdbcpp.api.method.read.ResultBuildStrategy;
                        import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;

                        class Result {
                            private Long id;
                            private Result() {}
                        }

                        @DAO
                        public interface InvalidDAO {
                            @Query("SELECT 1")
                            @ResultBuildStrategy(value = ResultBuildStrategyType.BUILDER, builderFactoryMethod = "   ")
                            Result find();
                        }
                        """,
                        "For use builder strategy with method find, @ResultBuildStrategy.builderFactoryMethod must not be blank"
                ),
                Arguments.of(
                        "builder mapping with blank terminal method name",
                        """
                        package com.example;

                        import br.com.jdbcpp.api.DAO;
                        import br.com.jdbcpp.api.method.read.Query;
                        import br.com.jdbcpp.api.method.read.ResultBuildStrategy;
                        import br.com.jdbcpp.api.method.read.ResultBuildStrategyType;

                        class Result {
                            private Long id;
                            private Result() {}
                        }

                        @DAO
                        public interface InvalidDAO {
                            @Query("SELECT 1")
                            @ResultBuildStrategy(value = ResultBuildStrategyType.BUILDER, builderTerminalMethod = "   ")
                            Result find();
                        }
                        """,
                        "For use builder strategy with method find, @ResultBuildStrategy.builderTerminalMethod must not be blank"
                )
        );
    }
}

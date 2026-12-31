package br.com.jdbcpp.processor;

import com.google.testing.compile.JavaFileObjects;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static com.google.testing.compile.CompilationSubject.assertThat;
import static com.google.testing.compile.Compiler.javac;

class DAOProcessorTest {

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
                )
        );
    }
}

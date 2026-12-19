package br.com.jdbcpp.processor.util;

import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import util.extension.Fixture;
import util.extension.FixtureElement;
import util.extension.MicroProcessorExtension;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.TypeElement;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "util/AnnotationUtil/AnnotationUtilTest.txt",
        packageName = "com.example"
)
class AnnotationUtilTest {

    @FixtureElement
    private TypeElement fixture;

    private static Stream<Arguments> shouldCheckIfAnnotationIsNotJdbcpp() {
        return Stream.of(
                Arguments.of("DAO", false),
                Arguments.of("Deprecated", true)
        );
    }

    @ParameterizedTest
    @MethodSource
    void shouldCheckIfAnnotationIsNotJdbcpp(final String annotationName,
                                            final boolean expected) {
        final var annotation = findAnnotation(annotationName);

        assertThat(AnnotationUtil.isNotJdbcppAnnotation(annotation)).isEqualTo(expected);
    }

    private AnnotationMirror findAnnotation(final String annotationName) {
        return fixture.getAnnotationMirrors().stream()
                .filter(annotation -> ((TypeElement) annotation.getAnnotationType().asElement())
                        .getSimpleName()
                        .contentEquals(annotationName))
                .findFirst()
                .orElseThrow();
    }

}

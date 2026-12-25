package br.com.jdbcpp.processor.service.dao.statement;

import br.com.jdbcpp.processor.dto.method.customization.InputMapRangeInfo;
import br.com.jdbcpp.processor.dto.method.customization.OperationCustomize;
import br.com.jdbcpp.processor.dto.parameter.ParamInfo;
import br.com.jdbcpp.processor.dto.parameter.SimpleParamInfo;
import br.com.jdbcpp.processor.dto.statement.StatementInfo;
import br.com.jdbcpp.processor.dto.statement.StatementParam;
import br.com.jdbcpp.processor.service.dao.statement.param.SimpleParamResolver;
import com.palantir.javapoet.MethodSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import util.extension.Fixture;
import util.extension.MicroProcessorExtension;
import util.extension.ProcessingEnv;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MicroProcessorExtension.class)
@Fixture(
        resourcePath = "service/dao/statement/StatementInputBuilderTest.txt",
        packageName = "com.example"
)
class StatementInputBuilderTest {

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;

    @Test
    void shouldBindSimpleParamsByDefault() {
        final var nameParam = simpleParam("name", type(String.class), "name", "name");
        final var idParam = simpleParam("id", type(Long.class), "id", "id");
        final var statementInfo = new StatementInfo(
                List.of("UPDATE users SET name = ?, id = ?"),
                List.of(StatementParam.simple("name"), StatementParam.simple("id"))
        );
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                List.of(nameParam, idParam),
                null,
                statementInfo,
                resolver(List.of(nameParam, idParam)),
                "stmt"
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  var paramIndex = 1;
                  stmt.setString(paramIndex++, name);
                  stmt.setObject(paramIndex++, id);
                }
                """);
    }

    @Test
    void shouldBindSimpleParamsWhenCustomizeHasNoInputMapRange() {
        final var nameParam = simpleParam("name", type(String.class), "name", "name");
        final var statementInfo = new StatementInfo(
                List.of("INSERT INTO users (name) VALUES (?)"),
                List.of(StatementParam.simple("name"))
        );
        final var operationCustomize = new OperationCustomize(null, null, null, List.of(), List.of());
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                List.of(nameParam),
                operationCustomize,
                statementInfo,
                resolver(List.of(nameParam)),
                "stmt"
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  var paramIndex = 1;
                  stmt.setString(paramIndex++, name);
                }
                """);
    }

    @Test
    void shouldBindFullCustomInputMap() {
        final var nameParam = simpleParam("name", type(String.class), "name", "name");
        final var idParam = simpleParam("id", type(Long.class), "id", "id");
        final var operationCustomize = new OperationCustomize(
                "insertData",
                null,
                null,
                List.of(),
                List.of()
        );
        final var statementInfo = new StatementInfo(
                List.of("INSERT INTO users (name, id) VALUES (?, ?)"),
                List.of(StatementParam.simple("name"), StatementParam.simple("id"))
        );
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                List.of(nameParam, idParam),
                operationCustomize,
                statementInfo,
                resolver(List.of(nameParam, idParam)),
                "stmt"
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  insertData(stmt, name, id);
                }
                """);
    }

    @Test
    void shouldBindPartialCustomColumnsFromInputMapRange() {
        final var idParam = simpleParam("id", type(Long.class), "id", "id");
        final var nameParam = simpleParam("name", type(String.class), "name", "name");
        final var ageParam = simpleParam("age", type(Integer.class), "age", "age");
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                null,
                List.of(new InputMapRangeInfo("insertRange", 2, 3)),
                List.of()
        );
        final var statementInfo = new StatementInfo(
                List.of("INSERT INTO users (id, name, age) VALUES (?, ?, ?)"),
                List.of(
                        StatementParam.simple("id"),
                        StatementParam.simple("name"),
                        StatementParam.simple("age")
                )
        );
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                List.of(idParam, nameParam, ageParam),
                operationCustomize,
                statementInfo,
                resolver(List.of(idParam, nameParam, ageParam)),
                "stmt"
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  var paramIndex = 1;
                  stmt.setObject(paramIndex++, id);
                  insertRange(stmt, id, name, age,2);
                  paramIndex += 2;
                }
                """);
    }

    @Test
    void shouldBindContainerParamInLoop() {
        final var longType = type(Long.class);
        final var idsParam = containerParam("ids", parameterizedType(List.class, longType), longType);
        final var statementInfo = new StatementInfo(
                List.of("DELETE FROM users WHERE id IN (?)"),
                List.of(StatementParam.many("ids"))
        );
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                List.of(idsParam),
                null,
                statementInfo,
                resolver(List.of(idsParam)),
                "stmt"
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  var paramIndex = 1;
                  for (final var x : ids) {
                    stmt.setObject(paramIndex++, x);
                  }
                }
                """);
    }

    @Test
    void shouldBindCustomEnumUsingEnumMethodTypeAndPath() {
        final var statusType = type("com.example.StatementInputBuilderTest.Status");
        final var statusParam = SimpleParamInfo.builder()
                .withName("status")
                .withType(statusType)
                .withCustomEnum(true)
                .withContainerType(null)
                .withQueryParamName("status")
                .withConvertMethod("status.code()")
                .withAnnotations(List.of())
                .withIgnore(false)
                .withEnumMethodType(type(String.class))
                .build();
        final var statementInfo = new StatementInfo(
                List.of("INSERT INTO users (status) VALUES (?)"),
                List.of(StatementParam.simple("status"))
        );
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                List.of(statusParam),
                null,
                statementInfo,
                resolver(List.of(statusParam)),
                "stmt"
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  var paramIndex = 1;
                  stmt.setString(paramIndex++, status.code());
                }
                """);
    }

    @Test
    void shouldUseCustomTypeForInputSetter() {
        final var priorityParam = SimpleParamInfo.builder()
                .withName("priority")
                .withType(type(Long.class))
                .withCustomEnum(false)
                .withContainerType(null)
                .withQueryParamName("priority")
                .withConvertMethod("priority")
                .withAnnotations(List.of())
                .withIgnore(false)
                .withEnumMethodType(null)
                .withCustomType("long")
                .build();
        final var statementInfo = new StatementInfo(
                List.of("INSERT INTO users (priority) VALUES (?)"),
                List.of(StatementParam.simple("priority"))
        );
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                List.of(priorityParam),
                null,
                statementInfo,
                resolver(List.of(priorityParam)),
                "stmt"
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  var paramIndex = 1;
                  stmt.setLong(paramIndex++, priority);
                }
                """);
    }

    @Test
    void shouldPreferCustomTypeOverEnumMethodType() {
        final var statusType = type("com.example.StatementInputBuilderTest.Status");
        final var statusParam = SimpleParamInfo.builder()
                .withName("status")
                .withType(statusType)
                .withCustomEnum(true)
                .withContainerType(null)
                .withQueryParamName("status")
                .withConvertMethod("status.ordinal()")
                .withAnnotations(List.of())
                .withIgnore(false)
                .withEnumMethodType(processingEnv.getTypeUtils().getPrimitiveType(TypeKind.INT))
                .withCustomType("long")
                .build();
        final var statementInfo = new StatementInfo(
                List.of("INSERT INTO users (status) VALUES (?)"),
                List.of(StatementParam.simple("status"))
        );
        final var methodBuilder = methodBuilder();

        createBuilder().build(
                methodBuilder,
                List.of(statusParam),
                null,
                statementInfo,
                resolver(List.of(statusParam)),
                "stmt"
        );

        assertThat(methodBuilder.build().toString()).isEqualToNormalizingNewlines("""
                void test() {
                  var paramIndex = 1;
                  stmt.setLong(paramIndex++, status.ordinal());
                }
                """);
    }

    @Test
    void shouldRejectInvalidInputMapRange() {
        final var idParam = simpleParam("id", type(Long.class), "id", "id");
        final var operationCustomize = new OperationCustomize(
                null,
                null,
                null,
                List.of(new InputMapRangeInfo("insertRange", 2, 1)),
                List.of()
        );
        final var statementInfo = new StatementInfo(
                List.of("INSERT INTO users (id) VALUES (?)"),
                List.of(StatementParam.simple("id"))
        );

        assertThatThrownBy(() -> createBuilder().build(
                methodBuilder(),
                List.of(idParam),
                operationCustomize,
                statementInfo,
                resolver(List.of(idParam)),
                "stmt"
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid @InputMapRange for method insertRange: start must be >= 1 and end must be >= start");
    }

    @Test
    void shouldRejectUnknownStatementParam() {
        final var nameParam = simpleParam("name", type(String.class), "name", "name");
        final var statementInfo = new StatementInfo(
                List.of("INSERT INTO users (name) VALUES (?)"),
                List.of(StatementParam.simple("missing"))
        );

        assertThatThrownBy(() -> createBuilder().build(
                methodBuilder(),
                List.of(nameParam),
                null,
                statementInfo,
                resolver(List.of(nameParam)),
                "stmt"
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Param missing not found in method testMethod");
    }

    private StatementInputBuilder createBuilder() {
        return new StatementInputBuilder();
    }

    private static MethodSpec.Builder methodBuilder() {
        return MethodSpec.methodBuilder("test").returns(void.class);
    }

    private static SimpleParamResolver resolver(final List<SimpleParamInfo> params) {
        return new SimpleParamResolver(
                "testMethod",
                params,
                params.stream().map(ParamInfo.class::cast).toList()
        );
    }

    private SimpleParamInfo simpleParam(final String name,
                                        final TypeMirror type,
                                        final String queryParamName,
                                        final String convertMethod) {
        return SimpleParamInfo.builder()
                .withName(name)
                .withType(type)
                .withCustomEnum(false)
                .withContainerType(null)
                .withQueryParamName(queryParamName)
                .withConvertMethod(convertMethod)
                .withAnnotations(List.of())
                .withIgnore(false)
                .withEnumMethodType(null)
                .build();
    }

    private SimpleParamInfo containerParam(final String name,
                                           final TypeMirror type,
                                           final TypeMirror containerType) {
        return SimpleParamInfo.builder()
                .withName(name)
                .withType(type)
                .withCustomEnum(false)
                .withContainerType(containerType)
                .withQueryParamName(name)
                .withConvertMethod(name)
                .withAnnotations(List.of())
                .withIgnore(false)
                .withEnumMethodType(null)
                .build();
    }

    private TypeMirror parameterizedType(final Class<?> rawType, final TypeMirror elementType) {
        final var typeElement = processingEnv.getElementUtils().getTypeElement(rawType.getCanonicalName());
        return processingEnv.getTypeUtils().getDeclaredType(typeElement, elementType);
    }

    private TypeMirror type(final Class<?> type) {
        return type(type.getCanonicalName());
    }

    private TypeMirror type(final String canonicalName) {
        return processingEnv.getElementUtils().getTypeElement(canonicalName).asType();
    }

}

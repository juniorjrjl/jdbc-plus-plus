package br.com.jdbcpp.processor.facade;

import br.com.jdbcpp.api.DAO;
import br.com.jdbcpp.processor.dto.DAOImplInfo;
import br.com.jdbcpp.processor.dto.constructor.ConstructorInfo;
import br.com.jdbcpp.processor.dto.constructor.ConstructorParamInfo;
import br.com.jdbcpp.processor.dto.method.InsertMethod;
import br.com.jdbcpp.processor.dto.method.SelectNullableMethodInfo;
import br.com.jdbcpp.processor.exception.InvalidDAOException;
import br.com.jdbcpp.processor.exception.ReadDAOFacadeException;
import br.com.jdbcpp.processor.service.DAOGenerator;
import br.com.jdbcpp.processor.service.constructor.ConstructorFactory;
import br.com.jdbcpp.processor.service.method.MethodInfoDelegator;
import br.com.jdbcpp.processor.service.validation.DAOValidator;
import com.palantir.javapoet.JavaFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import util.extension.Fixture;
import util.extension.FixtureElement;
import util.extension.MicroProcessorExtension;
import util.extension.ProcessingEnv;

import javax.annotation.processing.Filer;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.ElementFilter;
import javax.sql.DataSource;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith({MockitoExtension.class, MicroProcessorExtension.class})
@Fixture(
        resourcePath = "facade/ProcessorFacadeTest.txt",
        packageName = "com.example"
)
class ProcessorFacadeTest {

    @Mock
    private RoundEnvironment roundEnv;
    @Mock
    private DAOValidator daoValidator;
    @Mock
    private ConstructorFactory constructorFactory;
    @Mock
    private MethodInfoDelegator methodInfoDelegator;
    @Mock
    private DAOGenerator daoGenerator;
    @Mock
    private Filer filer;

    @ProcessingEnv
    private ProcessingEnvironment processingEnv;
    @FixtureElement
    private TypeElement fixture;

    @Test
    void shouldProcessInterfaceDAOSuccessfully() throws Exception {
        final var daoElement = fixture;
        final var findByIdMethod = getMethod("findById");
        final var insertMethod = getMethod("insert");
        final var expectedSelect = mock(SelectNullableMethodInfo.class);
        final var expectedInsert = mock(InsertMethod.class);
        final var facade = createFacade();

        doReturn(Set.of(daoElement)).when(roundEnv).getElementsAnnotatedWith(DAO.class);
        when(daoValidator.validateAndResolve(daoElement)).thenReturn(Optional.empty());
        when(methodInfoDelegator.build(findByIdMethod)).thenReturn(expectedSelect);
        when(methodInfoDelegator.build(insertMethod)).thenReturn(expectedInsert);
        final var javaFile = mock(JavaFile.class);
        when(daoGenerator.build(any())).thenReturn(javaFile);

        facade.process();

        verify(daoValidator).validateAndResolve(daoElement);
        verifyNoInteractions(constructorFactory);
        final var methodCaptor = ArgumentCaptor.forClass(ExecutableElement.class);
        verify(methodInfoDelegator, times(2)).build(methodCaptor.capture());
        assertThat(methodCaptor.getAllValues())
                .extracting(method -> method.getSimpleName().toString())
                .containsExactly("findById", "insert");
        final var daoImplInfoCaptor = ArgumentCaptor.forClass(DAOImplInfo.class);
        verify(daoGenerator).build(daoImplInfoCaptor.capture());
        final var daoImplInfo = daoImplInfoCaptor.getValue();

        assertThat(daoImplInfo.name()).isEqualTo("com.example.ProcessorFacadeTest");
        assertThat(daoImplInfo.packageName()).isEqualTo("com.example");
        assertThat(daoImplInfo.constructor()).isNull();
        assertThat(daoImplInfo.methods()).containsExactly(expectedSelect, expectedInsert);
        assertThat(daoImplInfo.annotations())
                .extracting(annotation -> ((TypeElement) annotation.getAnnotationType().asElement())
                        .getQualifiedName().toString())
                .containsExactly("java.lang.Deprecated");
        verify(javaFile).writeTo(filer);
    }

    @Test
    void shouldProcessAbstractDAOSuccessfully() throws Exception {
        final var daoElement = processingEnv.getElementUtils()
                .getTypeElement("com.example.ProcessorFacadeTest.ProcessorFacadeTestAbstractDAO");
        final var constructor = ElementFilter.constructorsIn(daoElement.getEnclosedElements()).getFirst();
        final var findByIdMethod = getMethod(daoElement, "findById");
        final var expectedSelect = mock(SelectNullableMethodInfo.class);
        final var dataSourceType = processingEnv.getElementUtils()
                .getTypeElement(DataSource.class.getCanonicalName())
                .asType();
        final var expectedConstructor = new ConstructorInfo(List.of(
                new ConstructorParamInfo("dataSource", dataSourceType, List.of())
        ));
        final var facade = createFacade();

        doReturn(Set.of(daoElement)).when(roundEnv).getElementsAnnotatedWith(DAO.class);
        when(daoValidator.validateAndResolve(daoElement)).thenReturn(Optional.of(constructor));
        when(constructorFactory.build(constructor)).thenReturn(expectedConstructor);
        when(methodInfoDelegator.build(findByIdMethod)).thenReturn(expectedSelect);
        final var javaFile = mock(JavaFile.class);
        when(daoGenerator.build(any())).thenReturn(javaFile);

        facade.process();

        verify(daoValidator).validateAndResolve(daoElement);
        verify(constructorFactory).build(constructor);
        verify(methodInfoDelegator).build(findByIdMethod);
        final var daoImplInfoCaptor = ArgumentCaptor.forClass(DAOImplInfo.class);
        verify(daoGenerator).build(daoImplInfoCaptor.capture());
        final var daoImplInfo = daoImplInfoCaptor.getValue();

        assertThat(daoImplInfo.name())
                .isEqualTo("com.example.ProcessorFacadeTest.ProcessorFacadeTestAbstractDAO");
        assertThat(daoImplInfo.packageName()).isEqualTo("com.example");
        assertThat(daoImplInfo.constructor()).isEqualTo(expectedConstructor);
        assertThat(daoImplInfo.methods()).containsExactly(expectedSelect);
        assertThat(daoImplInfo.annotations()).isEmpty();
        verify(javaFile).writeTo(filer);
    }

    @Test
    void shouldThrowExceptionWhenNoDAOsFound() {
        final var facade = createFacade();

        when(roundEnv.getElementsAnnotatedWith(DAO.class)).thenReturn(Set.of());

        assertThatThrownBy(facade::process)
                .isInstanceOf(ReadDAOFacadeException.class)
                .hasMessageContaining("No DAOs found");
    }

    @Test
    void shouldThrowExceptionWhenDAOHasNoAnnotatedMethods() throws Exception {
        final var daoElement = processingEnv.getElementUtils()
                .getTypeElement("com.example.ProcessorFacadeTest.ProcessorFacadeTestNoMethods");
        final var facade = createFacade();
        doReturn(Set.of(daoElement)).when(roundEnv).getElementsAnnotatedWith(DAO.class);
        when(daoValidator.validateAndResolve(daoElement)).thenReturn(Optional.empty());

        assertThatThrownBy(facade::process)
                .isInstanceOf(InvalidDAOException.class)
                .hasMessage(
                        "DAO interface com.example.ProcessorFacadeTest.ProcessorFacadeTestNoMethods must have at least one method annotated with @Query or @Command"
                );

        verify(methodInfoDelegator, never()).build(any());
        verifyNoInteractions(daoGenerator);
    }

    private ExecutableElement getMethod(final String methodName) {
        return getMethod(fixture, methodName);
    }

    private static ExecutableElement getMethod(final TypeElement typeElement, final String methodName) {
        return ElementFilter.methodsIn(typeElement.getEnclosedElements())
                .stream()
                .filter(method -> method.getSimpleName().contentEquals(methodName))
                .findFirst()
                .orElseThrow();
    }

    private ProcessorFacade createFacade() {
        return new ProcessorFacade(
                roundEnv,
                processingEnv.getElementUtils(),
                daoValidator,
                constructorFactory,
                methodInfoDelegator,
                daoGenerator,
                filer
        );
    }
}

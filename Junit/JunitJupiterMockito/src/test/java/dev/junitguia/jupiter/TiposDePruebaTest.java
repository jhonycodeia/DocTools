package dev.junitguia.jupiter;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.junit.jupiter.api.ClassTemplate;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ClassTemplateInvocationContext;
import org.junit.jupiter.api.extension.ClassTemplateInvocationContextProvider;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.Extension;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.jupiter.api.extension.TestTemplateInvocationContext;
import org.junit.jupiter.api.extension.TestTemplateInvocationContextProvider;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicContainer.dynamicContainer;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

class TiposDePruebaTest {

    /** RepeatedTest repite el mismo código y RepetitionInfo identifica la invocación. */
    @RepeatedTest(value = 3, failureThreshold = 1, name = "intento {currentRepetition}/{totalRepetitions}")
    @Execution(ExecutionMode.SAME_THREAD)
    void repiteUnaOperacionSinCambiarSusDatos(RepetitionInfo repeticion) {
        assertEquals(3, repeticion.getTotalRepetitions());
        assertTrue(repeticion.getCurrentRepetition() >= 1);
        assertEquals("LIBRO", "libro".toUpperCase(Locale.ROOT));
    }

    /** TestFactory genera un árbol de casos. Cada lambda dinámica comprueba un artículo diferente. */
    @TestFactory
    Stream<DynamicNode> creaPruebasDinamicas() {
        return Stream.of(dynamicContainer("productos",
                Stream.of("libro", "cuaderno").map(articulo ->
                        dynamicTest("conserva nombre de " + articulo,
                                () -> assertEquals(articulo, (" " + articulo).strip())))));
    }

    /** TestTemplate recibe del proveedor un contexto y extensiones por cada invocación. */
    @TestTemplate
    @ExtendWith(ProveedorDeMetodos.class)
    void ejecutaUnaPlantillaDeMetodo(Caso caso) {
        assertTrue(caso.nombre().length() >= 4);
    }

    record Caso(String nombre) {
    }

    record ResuelveCaso(Caso caso) implements ParameterResolver {
        @Override
        public boolean supportsParameter(ParameterContext parametro, ExtensionContext contexto) {
            return parametro.getParameter().getType() == Caso.class;
        }

        @Override
        public Object resolveParameter(ParameterContext parametro, ExtensionContext contexto) {
            return caso;
        }
    }

    static class ProveedorDeMetodos implements TestTemplateInvocationContextProvider {
        @Override
        public boolean supportsTestTemplate(ExtensionContext contexto) {
            return true;
        }

        @Override
        public Stream<TestTemplateInvocationContext> provideTestTemplateInvocationContexts(
                ExtensionContext contexto) {
            return Stream.of("libro", "lápiz").map(nombre -> new TestTemplateInvocationContext() {
                @Override
                public String getDisplayName(int indice) {
                    return indice + " · " + nombre;
                }

                @Override
                public List<Extension> getAdditionalExtensions() {
                    return List.of(new ResuelveCaso(new Caso(nombre)));
                }
            });
        }
    }
}

@ClassTemplate
@ExtendWith(PlantillaDeClaseTest.ProveedorDeClases.class)
class PlantillaDeClaseTest {

    /** Ejecuta todos los métodos de la clase con el resolver del contexto actual. */
    @Test
    void pruebaUnModoDelCatalogo(TiposDePruebaTest.Caso caso) {
        assertTrue(List.of("memoria", "archivo").contains(caso.nombre()));
    }

    /** Las invocaciones de clase también conservan los datos para sus otros métodos. */
    @Test
    void compruebaIdentificadorDelModo(TiposDePruebaTest.Caso caso) {
        assertFalse(caso.nombre().isBlank());
    }

    static class ProveedorDeClases implements ClassTemplateInvocationContextProvider {
        @Override
        public boolean supportsClassTemplate(ExtensionContext contexto) {
            return true;
        }

        @Override
        public Stream<ClassTemplateInvocationContext> provideClassTemplateInvocationContexts(
                ExtensionContext contexto) {
            return Stream.of("memoria", "archivo").map(nombre -> new ClassTemplateInvocationContext() {
                @Override
                public String getDisplayName(int indice) {
                    return indice + " · " + nombre;
                }

                @Override
                public List<Extension> getAdditionalExtensions() {
                    return List.of(new TiposDePruebaTest.ResuelveCaso(new TiposDePruebaTest.Caso(nombre)));
                }
            });
        }
    }
}

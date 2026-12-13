package dev.junitguia.jupiter;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.extension.TestInstancePostProcessor;
import org.junit.jupiter.api.extension.TestWatcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith({ExtensionesTest.InicializaBitacora.class, ExtensionesTest.EntregaBitacora.class})
class ExtensionesTest {

    @RegisterExtension
    final InterceptorDePrueba interceptor = new InterceptorDePrueba();

    private String modo;

    /** Los callbacks de extensión BeforeEach se ejecutan antes del método BeforeEach del fixture. */
    @BeforeEach
    void preparaPrueba(Bitacora bitacora) {
        bitacora.marcas().add("fixture");
    }

    /** La extensión declarativa prepara el contexto y la programática envuelve el método. */
    @Test
    void usaExtensionesDeclarativasYProgramaticas(Bitacora bitacora) {
        assertEquals("pruebas", modo);
        assertEquals(List.of("extensión", "fixture", "interceptor"), bitacora.marcas());
        bitacora.marcas().add("método");
    }

    /** La salida del interceptor se completa antes del método AfterEach. */
    @AfterEach
    void compruebaSalida(Bitacora bitacora) {
        assertEquals(List.of("extensión", "fixture", "interceptor", "método", "salida"),
                bitacora.marcas());
    }

    private static ExtensionContext.Store almacen(ExtensionContext contexto) {
        return contexto.getStore(ExtensionContext.Namespace.create(ExtensionesTest.class));
    }

    record Bitacora(List<String> marcas) {
    }

    static class InicializaBitacora implements BeforeEachCallback, TestInstancePostProcessor,
            ExecutionCondition, TestWatcher {

        @Override
        public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext contexto) {
            if (Boolean.getBoolean("dev.junitguia.extensiones.omitir")) {
                return ConditionEvaluationResult.disabled("omitida mediante propiedad del ejemplo");
            }
            return ConditionEvaluationResult.enabled("extensión disponible");
        }

        @Override
        public void postProcessTestInstance(Object instancia, ExtensionContext contexto) {
            ((ExtensionesTest) instancia).modo = "pruebas";
        }

        @Override
        public void beforeEach(ExtensionContext contexto) {
            almacen(contexto).put(Bitacora.class, new Bitacora(new ArrayList<>(List.of("extensión"))));
        }

        @Override
        public void testSuccessful(ExtensionContext contexto) {
            contexto.publishReportEntry("extensión", "prueba completada");
        }
    }

    static class EntregaBitacora implements ParameterResolver {
        @Override
        public boolean supportsParameter(ParameterContext parametro, ExtensionContext contexto) {
            return parametro.getParameter().getType() == Bitacora.class;
        }

        @Override
        public Object resolveParameter(ParameterContext parametro, ExtensionContext contexto) {
            return almacen(contexto).get(Bitacora.class, Bitacora.class);
        }
    }

    static class InterceptorDePrueba implements InvocationInterceptor {
        @Override
        public void interceptTestMethod(Invocation<Void> invocacion, ReflectiveInvocationContext<Method> metodo,
                                        ExtensionContext contexto) throws Throwable {
            Bitacora bitacora = almacen(contexto).get(Bitacora.class, Bitacora.class);
            bitacora.marcas().add("interceptor");
            try {
                invocacion.proceed();
            } finally {
                bitacora.marcas().add("salida");
            }
        }
    }

    /** Muestra el alcance de una extensión declarada sobre un solo método. */
    @Test
    @ExtendWith(ExtensionesTest.SoloEsteMetodo.class)
    void aceptaUnaExtensionDeMetodo(TestMarker marcador, Bitacora bitacora) {
        assertTrue(marcador.activo());
        bitacora.marcas().add("método");
    }

    record TestMarker(boolean activo) {
    }

    static class SoloEsteMetodo implements ParameterResolver {
        @Override
        public boolean supportsParameter(ParameterContext parametro, ExtensionContext contexto) {
            return parametro.getParameter().getType() == TestMarker.class;
        }

        @Override
        public Object resolveParameter(ParameterContext parametro, ExtensionContext contexto) {
            return new TestMarker(true);
        }
    }
}

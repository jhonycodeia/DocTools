package dev.junitguia.mockito;

import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;
import org.mockito.MockitoSession;
import org.mockito.exceptions.misusing.PotentialStubbingProblem;
import org.mockito.exceptions.misusing.UnnecessaryStubbingException;
import org.mockito.quality.Strictness;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockitoSession;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class CicloMockitoTest {
    /** Inicializa y cierra anotaciones manualmente e ilustra la inyección por setter y campo privado. */
    @Test
    void manejaOpenMocksConUnRecursoCerrable() throws Exception {
        var fixture = new FixtureAnotado();
        try (AutoCloseable anotaciones = MockitoAnnotations.openMocks(fixture)) {
            when(fixture.principal.leer("A")).thenReturn("principal");
            when(fixture.respaldo.leer("A")).thenReturn("respaldo");
            fixture.reloj.when(RelojLegado::hoy).thenReturn("día simulado");

            assertEquals("principal/respaldo/día simulado", fixture.servicio.formatear("A"));
            assertTrue(fixture.servicio.encendidoPorSetter);
            assertSame(fixture.principal, fixture.servicio.principal);
            assertSame(fixture.respaldo, fixture.servicio.respaldo);
        }

        assertEquals("día real", RelojLegado.hoy());
    }

    /** Confirma que STRICT_STUBS detecta un stubbing que quedó sin usar al cerrar la sesión. */
    @Test
    void detectaStubsSinUsoConUnaSesionEstricta() {
        var fixture = new FixtureSesion();
        MockitoSession sesion = iniciarSesion(fixture, Strictness.STRICT_STUBS);
        try {
            when(fixture.repositorio.leer("A")).thenReturn("preparado");
        } finally {
            assertThrows(UnnecessaryStubbingException.class, sesion::finishMocking);
        }
    }

    /** Detecta argumentos que difieren del stubbing al invocar desde la clase que se está probando. */
    @Test
    void detectaUnaDiscrepanciaDeArgumentosEnElCodigoBajoPrueba() {
        var fixture = new FixtureSesion();
        MockitoSession sesion = iniciarSesion(fixture, Strictness.STRICT_STUBS);
        try {
            when(fixture.repositorio.leer("A")).thenReturn("preparado");
            var consulta = new ConsultaRepositorioFixture(fixture.repositorio);

            var error = assertThrows(PotentialStubbingProblem.class, () -> consulta.ejecutar("B"));
            assertTrue(error.getMessage().contains("leer"));
        } finally {
            sesion.finishMocking();
        }
    }

    /** Muestra la verificación automática de invocaciones stubbeadas en una sesión estricta. */
    @Test
    void verificaAutomaticamenteLosStubsUsadosConStrictStubs() {
        var fixture = new FixtureSesion();
        MockitoSession sesion = iniciarSesion(fixture, Strictness.STRICT_STUBS);
        try {
            when(fixture.repositorio.leer("A")).thenReturn("valor");

            assertEquals("valor", fixture.repositorio.leer("A"));
            verifyNoMoreInteractions(fixture.repositorio);
        } finally {
            sesion.finishMocking();
        }
    }

    /** Permite un stub opcional a nivel de llamada y configura leniencia a nivel de mock con dos sintaxis. */
    @Test
    void habilitaLenienciaEnElAlcanceQueLaNecesita() {
        var fixture = new FixtureSesion();
        MockitoSession sesion = iniciarSesion(fixture, Strictness.STRICT_STUBS);
        try {
            Repositorio tolerante = mock(Repositorio.class, withSettings().strictness(Strictness.LENIENT));
            lenient().when(fixture.repositorio.leer("A")).thenReturn("opcional");
            when(tolerante.leer("A")).thenReturn("opcional");
            when(fixture.anotado.leer("A")).thenReturn("opcional");

            verifyNoInteractions(fixture.repositorio, tolerante, fixture.anotado);
        } finally {
            sesion.finishMocking();
        }
    }

    /** Captura el diagnóstico de WARN con el logger de sesión y permite finalizar la prueba. */
    @Test
    void recibeAdvertenciasDeStubsSinUso() {
        var fixture = new FixtureSesion();
        var avisos = new ArrayList<String>();
        MockitoSession sesion = mockitoSession().initMocks(fixture).name("consulta")
                .strictness(Strictness.WARN).logger(avisos::add).startMocking();
        try {
            when(fixture.repositorio.leer("A")).thenReturn("preparado");
        } finally {
            sesion.finishMocking();
        }

        assertTrue(avisos.stream().anyMatch(aviso -> aviso.contains("Unused")));
    }

    private static MockitoSession iniciarSesion(FixtureSesion fixture, Strictness strictness) {
        return mockitoSession().initMocks(fixture).strictness(strictness).startMocking();
    }

    interface Repositorio {
        String leer(String clave);
    }

    static class ServicioConSetter {
        private Repositorio principal;
        private Repositorio respaldo;
        private boolean encendidoPorSetter;

        public void setPrincipal(Repositorio principal) {
            this.principal = principal;
            this.encendidoPorSetter = true;
        }

        String formatear(String clave) {
            return principal.leer(clave) + "/" + respaldo.leer(clave) + "/" + RelojLegado.hoy();
        }
    }

    static final class RelojLegado {
        static String hoy() {
            return "día real";
        }
    }

    static final class FixtureAnotado {
        @Mock
        Repositorio principal;

        @Mock
        Repositorio respaldo;

        @Mock
        MockedStatic<RelojLegado> reloj;

        @InjectMocks
        ServicioConSetter servicio;
    }

    static final class FixtureSesion {
        @Mock
        Repositorio repositorio;

        @Mock(strictness = Mock.Strictness.LENIENT)
        Repositorio anotado;
    }
}

package dev.junitguia.mockito;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.atMost;
import static org.mockito.Mockito.atMostOnce;
import static org.mockito.Mockito.calls;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.description;
import static org.mockito.Mockito.ignoreStubs;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.only;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class VerificacionMockitoTest {
    /** Expresa conteos exactos y cotas de verificación para llamadas con distintos argumentos. */
    @Test
    void compruebaFrecuenciasMinimasMaximasYExactas() {
        Canal canal = mock(Canal.class);
        canal.enviar("A");
        canal.enviar("B");
        canal.enviar("B");

        verify(canal).enviar("A");
        verify(canal, times(2)).enviar("B");
        verify(canal, atLeast(2)).enviar("B");
        verify(canal, atLeastOnce()).enviar("A");
        verify(canal, atMost(3)).enviar("B");
        verify(canal, atMostOnce()).enviar("A");
        verify(canal, never()).enviar("C");
        verifyNoMoreInteractions(canal);
    }

    /** Distingue ausencia total de llamadas, una única interacción y ausencia de llamadas sin verificar. */
    @Test
    void compruebaCeroInteraccionesOUnSoloEfecto() {
        Canal canal = mock(Canal.class);
        Canal respaldo = mock(Canal.class);
        verifyNoInteractions(canal, respaldo);

        canal.enviar("entregado");

        verify(canal, only()).enviar("entregado");
        verifyNoMoreInteractions(canal, respaldo);
    }

    /** Comprueba un protocolo entre dos colaboradores y consume llamadas en orden con calls. */
    @Test
    void verificaElOrdenEntreDosMocks() {
        Canal principal = mock(Canal.class);
        Canal auditoria = mock(Canal.class);
        principal.enviar("A");
        principal.enviar("A");
        auditoria.enviar("registrado");

        InOrder orden = inOrder(principal, auditoria);
        orden.verify(principal, calls(1)).enviar("A");
        orden.verify(principal).enviar("A");
        orden.verify(auditoria).enviar("registrado");
        orden.verifyNoMoreInteractions();
    }

    /** Explica la diferencia entre borrar interacciones y borrar todas las respuestas configuradas. */
    @Test
    void comparaClearInvocationsConReset() {
        Canal canal = mock(Canal.class);
        when(canal.estado()).thenReturn("abierto");
        canal.enviar("A");
        assertEquals("abierto", canal.estado());
        clearInvocations(canal);

        verifyNoInteractions(canal);
        assertEquals("abierto", canal.estado());
        reset(canal);
        verifyNoInteractions(canal);
        assertTrue(mockingDetails(canal).getStubbings().isEmpty());
    }

    /** Limita verifyNoMoreInteractions al contrato que interesa y excluye las llamadas ya stubbeadas. */
    @Test
    void ignoraInteraccionesStubbeadasAlVerificarLasRestantes() {
        Canal canal = mock(Canal.class);
        when(canal.estado()).thenReturn("listo");
        assertEquals("listo", canal.estado());
        canal.enviar("A");

        verify(canal).enviar("A");
        verifyNoMoreInteractions(ignoreStubs(canal));
    }

    /** Conserva el diagnóstico de Mockito y suma contexto propio al mensaje de una verificación fallida. */
    @Test
    void agregaUnaDescripcionAlFalloDeVerificacion() {
        Canal canal = mock(Canal.class);

        AssertionError error = assertThrows(AssertionError.class,
                () -> verify(canal, description("El recibo debe enviarse al confirmar")).enviar("recibo"));

        assertTrue(error.getMessage().contains("El recibo debe enviarse al confirmar"));
    }

    /** Espera una llamada del trabajador con timeout y usa after para observar una ausencia durante un intervalo. */
    @Test
    void verificaUnEfectoAsincronoConUnaEsperaAcotada() throws Exception {
        Canal canal = mock(Canal.class);
        try (var trabajadores = Executors.newVirtualThreadPerTaskExecutor()) {
            var futuro = trabajadores.submit(() -> canal.enviar("asíncrono"));

            verify(canal, timeout(5_000).times(1)).enviar("asíncrono");
            futuro.get(5, TimeUnit.SECONDS);
        }
        verify(canal, after(30).never()).enviar("duplicado");
    }

    interface Canal {
        void enviar(String contenido);

        String estado();
    }
}

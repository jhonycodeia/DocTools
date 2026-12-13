package dev.junitguia.mockito;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatcher;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalMatchers.and;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.AdditionalMatchers.geq;
import static org.mockito.AdditionalMatchers.lt;
import static org.mockito.AdditionalMatchers.not;
import static org.mockito.AdditionalMatchers.or;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.endsWith;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.intThat;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.matches;
import static org.mockito.ArgumentMatchers.notNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.ArgumentMatchers.refEq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MatchersYCapturaMockitoTest {
    /** Distingue el comodín sin tipo, los matchers tipados y el caso nulo explícito. */
    @Test
    void distingueNullDeLosMatchersTipados() {
        Bandeja bandeja = mock(Bandeja.class);
        when(bandeja.acepta(any(), eq("cualquiera"))).thenReturn(true);
        when(bandeja.acepta(anyString(), eq("texto"))).thenReturn(true);
        when(bandeja.acepta(isNull(), eq("nulo"))).thenReturn(true);
        when(bandeja.acepta(nullable(String.class), eq("opcional"))).thenReturn(true);
        when(bandeja.acepta(notNull(), eq("presente"))).thenReturn(true);

        assertTrue(bandeja.acepta(null, "cualquiera"));
        assertFalse(bandeja.acepta(null, "texto"));
        assertTrue(bandeja.acepta(null, "nulo"));
        assertTrue(bandeja.acepta(null, "opcional"));
        assertTrue(bandeja.acepta("A", "presente"));
        assertFalse(bandeja.acepta(null, "presente"));
    }

    /** Aplica tipo, igualdad, identidad, igualdad superficial por campos y coincidencias textuales. */
    @Test
    void seleccionaArgumentosPorValorIdentidadOTipo() {
        Bandeja bandeja = mock(Bandeja.class);
        Mensaje original = new Mensaje("A", 1);
        bandeja.enviar(original);
        Folio folio = new Folio("A", "observación original");
        bandeja.registrar(folio);
        bandeja.etiquetar("guia-junit-25.md");
        bandeja.agregar(List.of("A"));

        verify(bandeja).enviar(eq(new Mensaje("A", 1)));
        verify(bandeja).enviar(same(original));
        verify(bandeja, never()).enviar(same(new Mensaje("A", 1)));
        verify(bandeja).enviar(isA(Mensaje.class));
        verify(bandeja).registrar(refEq(new Folio("A", "otra observación"), "observacion"));
        verify(bandeja).etiquetar(startsWith("guia"));
        verify(bandeja).etiquetar(contains("junit"));
        verify(bandeja).etiquetar(endsWith(".md"));
        verify(bandeja).etiquetar(matches("guia-[a-z]+-\\d+\\.md"));
        verify(bandeja).agregar(anyList());
    }

    /** Usa matchers explícitos para primitivas y compone condiciones de comparación y arreglos. */
    @Test
    void combinaCondicionesYVerificaPrimitivas() {
        Bandeja bandeja = mock(Bandeja.class);
        bandeja.priorizar(4);
        bandeja.archivar(new byte[]{1, 2});

        verify(bandeja).priorizar(anyInt());
        verify(bandeja).priorizar(intThat(valor -> valor % 2 == 0));
        verify(bandeja).priorizar(and(geq(1), lt(5)));
        verify(bandeja).priorizar(or(eq(4), eq(8)));
        verify(bandeja).priorizar(not(eq(1)));
        verify(bandeja).archivar(aryEq(new byte[]{1, 2}));
    }

    /** Valida reglas reutilizables con ArgumentMatcher, restricciones locales con argThat y aserciones con assertArg. */
    @Test
    void compruebaElContenidoDelArgumento() {
        Bandeja bandeja = mock(Bandeja.class);
        bandeja.enviar(new Mensaje("Formulario", 3));

        verify(bandeja).enviar(argThat(new MensajeUrgente()));
        verify(bandeja).enviar(argThat(mensaje -> mensaje != null && mensaje.asunto().startsWith("Form")));
        verify(bandeja).enviar(assertArg(mensaje -> {
            assertEquals("Formulario", mensaje.asunto());
            assertEquals(3, mensaje.prioridad());
        }));
    }

    /** Captura todas las invocaciones de un método y conserva el tipo genérico por inferencia. */
    @Test
    void capturaLaUltimaListaYElHistorial() {
        Bandeja bandeja = mock(Bandeja.class);
        ArgumentCaptor<List<String>> captor = ArgumentCaptor.captor();
        List<String> ultima = List.of("B", "C");
        bandeja.agregar(List.of("A"));
        bandeja.agregar(ultima);

        verify(bandeja, times(2)).agregar(captor.capture());

        assertEquals(List.of(List.of("A"), List.of("B", "C")), captor.getAllValues());
        assertSame(ultima, captor.getValue());
    }

    /** Cuenta argumentos de varargs por posición y captura el arreglo completo de una invocación. */
    @Test
    void verificaVarargsPorAridadYComoArregloCompleto() {
        Bandeja bandeja = mock(Bandeja.class);
        bandeja.enviarA();
        bandeja.enviarA("A");
        bandeja.enviarA("B", "C");

        verify(bandeja).enviarA();
        verify(bandeja).enviarA(any(String.class));
        verify(bandeja).enviarA(any(String.class), eq("C"));
        verify(bandeja, times(3)).enviarA(any(String[].class));
        ArgumentCaptor<String[]> arreglo = ArgumentCaptor.forClass(String[].class);
        verify(bandeja, times(3)).enviarA(arreglo.capture());
        assertArrayEquals(new String[]{"B", "C"}, arreglo.getValue());
    }

    /** Produce y comprueba el diagnóstico que aparece al mezclar matchers y valores literales. */
    @Test
    void exigeMatcherParaCadaParametroSiLaLlamadaUsaUno() {
        Bandeja bandeja = mock(Bandeja.class);

        assertThrowsExactly(org.mockito.exceptions.misusing.InvalidUseOfMatchersException.class,
                () -> when(bandeja.acepta(anyString(), "literal")));

        assertTrue(org.mockito.Mockito.mockingDetails(bandeja).getStubbings().isEmpty());
    }

    interface Bandeja {
        boolean acepta(String dato, String clave);

        void enviar(Mensaje mensaje);

        void registrar(Folio folio);

        void etiquetar(String etiqueta);

        void archivar(byte[] contenido);

        void agregar(List<String> destinatarios);

        void priorizar(int valor);

        void enviarA(String... destinatarios);
    }

    record Mensaje(String asunto, int prioridad) {
    }

    static final class Folio {
        private final String codigo;
        private final String observacion;

        Folio(String codigo, String observacion) {
            this.codigo = codigo;
            this.observacion = observacion;
        }
    }

    static final class MensajeUrgente implements ArgumentMatcher<Mensaje> {
        @Override
        public boolean matches(Mensaje mensaje) {
            return mensaje != null && mensaje.prioridad() >= 3;
        }

        @Override
        public String toString() {
            return "mensaje con prioridad mínima de 3";
        }
    }
}

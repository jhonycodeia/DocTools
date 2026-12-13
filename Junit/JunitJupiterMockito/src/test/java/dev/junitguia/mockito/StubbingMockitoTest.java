package dev.junitguia.mockito;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalAnswers.answer;
import static org.mockito.AdditionalAnswers.answerVoid;
import static org.mockito.AdditionalAnswers.returnsElementsOf;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StubbingMockitoTest {
    /** Ilustra los valores iniciales de referencia, primitivos, colecciones y Optional de un mock. */
    @Test
    void devuelveValoresPredeterminadosSinStubs() throws IOException {
        Pasarela pasarela = mock(Pasarela.class);

        assertNull(pasarela.leer("clave"));
        assertEquals(0, pasarela.numeroDeEntradas());
        assertFalse(pasarela.disponible());
        assertTrue(pasarela.claves().isEmpty());
        assertTrue(pasarela.ultimaClave().isEmpty());
    }

    /** Simula un fallo transitorio seguido de dos respuestas y muestra cómo se repite la última. */
    @Test
    void programaRetornosYExcepcionesConsecutivos() throws IOException {
        Pasarela pasarela = mock(Pasarela.class);
        when(pasarela.leer("clave"))
                .thenThrow(new IOException("transitorio"))
                .thenReturn("primero", "último");

        assertEquals("transitorio", assertThrowsExactly(IOException.class, () -> pasarela.leer("clave")).getMessage());
        assertEquals("primero", pasarela.leer("clave"));
        assertEquals("último", pasarela.leer("clave"));
        assertEquals("último", pasarela.leer("clave"));
        verify(pasarela, times(4)).leer("clave");
    }

    /** Calcula respuestas a partir de los argumentos y recorre una secuencia de valores de prueba. */
    @Test
    void calculaResultadosConAnswerYAdditionalAnswers() throws IOException {
        Pasarela pasarela = mock(Pasarela.class);
        when(pasarela.leer(anyString()))
                .thenAnswer(invocacion -> invocacion.getArgument(0, String.class).toUpperCase(Locale.ROOT));
        when(pasarela.normalizar(anyString())).then(returnsFirstArg());
        when(pasarela.concatenar(anyString(), anyString()))
                .thenAnswer(answer((String izquierda, String derecha) -> izquierda + derecha));
        when(pasarela.claves()).then(returnsElementsOf(List.of(List.of("A"), List.of("B"))));

        assertEquals("ABC", pasarela.leer("abc"));
        assertEquals("original", pasarela.normalizar("original"));
        assertEquals("AB", pasarela.concatenar("A", "B"));
        assertEquals(List.of("A"), pasarela.claves());
        assertEquals(List.of("B"), pasarela.claves());
        assertEquals(List.of("B"), pasarela.claves());
    }

    /** Programa un método void para omitir una acción, observar una llamada y después lanzar una excepción. */
    @Test
    void configuraMetodosVoidConLaFamiliaDo() {
        Pasarela pasarela = mock(Pasarela.class);
        var observado = new AtomicReference<String>();
        doNothing()
                .doAnswer(invocacion -> {
                    observado.set(invocacion.getArgument(0));
                    return null;
                })
                .doThrow(new IllegalStateException("sin cupo"))
                .when(pasarela).guardar(anyString());

        pasarela.guardar("primero");
        assertNull(observado.get());
        pasarela.guardar("segundo");
        assertEquals("segundo", observado.get());
        assertEquals("sin cupo", assertThrowsExactly(IllegalStateException.class,
                () -> pasarela.guardar("tercero")).getMessage());
    }

    /** Usa doReturn para preparar un spy sin ejecutar el método real durante la configuración. */
    @Test
    void preparaUnSpySinLeerUnaListaVacia() {
        List<String> lista = spy(new ArrayList<>());
        doReturn("simulado", "siguiente").when(lista).get(0);

        assertEquals("simulado", lista.get(0));
        assertEquals("siguiente", lista.get(0));
        assertTrue(lista.isEmpty());
    }

    /** Invoca selectivamente un método concreto void y una implementación default de interfaz. */
    @Test
    void activaImplementacionesRealesEnUnMock() {
        Sello sello = mock(Sello.class);
        Pasarela pasarela = mock(Pasarela.class);
        doCallRealMethod().when(sello).escribirEn(anyString(), org.mockito.ArgumentMatchers.any());
        when(pasarela.normalizar(anyString())).thenCallRealMethod();
        var destino = new StringBuilder();

        sello.escribirEn("A", destino);

        assertEquals("[A]", destino.toString());
        assertEquals("texto", pasarela.normalizar(" texto "));
    }

    /** Aplica Given/When/Then con los alias BDD y una respuesta de void tipada. */
    @Test
    void escribeElMismoEscenarioConApiBdd() throws IOException {
        Pasarela pasarela = mock(Pasarela.class);
        var observado = new AtomicReference<String>();
        given(pasarela.leer("A")).willReturn("valor");
        willDoNothing().willAnswer(answerVoid(observado::set)).given(pasarela).guardar(anyString());
        willAnswer(invocacion -> invocacion.getArgument(0)).given(pasarela).normalizar(anyString());

        pasarela.guardar("primera");
        pasarela.guardar("segunda");

        assertEquals("segunda", observado.get());
        assertEquals("valor", pasarela.leer("A"));
        assertEquals("directo", pasarela.normalizar("directo"));
        then(pasarela).should(times(2)).guardar(anyString());
        then(pasarela).should().leer("A");
        then(pasarela).should().normalizar("directo");
        then(pasarela).shouldHaveNoMoreInteractions();
    }

    interface Pasarela {
        String leer(String clave) throws IOException;

        void guardar(String valor);

        int numeroDeEntradas();

        boolean disponible();

        List<String> claves();

        Optional<String> ultimaClave();

        String concatenar(String izquierda, String derecha);

        default String normalizar(String valor) {
            return valor.strip();
        }
    }

    static class Sello {
        void escribirEn(String texto, StringBuilder destino) {
            destino.append('[').append(texto).append(']');
        }
    }
}

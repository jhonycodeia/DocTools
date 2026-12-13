package dev.junitguia.mockito;

import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MetodosPrivadosTest {
    /** Demuestra el comportamiento del método privado mediante el resultado público y el argumento del colaborador. */
    @Test
    void observaUnaReglaPrivadaATravesDeLaApiPublica() {
        Emisor emisor = mock(Emisor.class);
        when(emisor.enviar("AB-12")).thenReturn("recibo");

        assertEquals("recibo", new Recepcion(emisor).procesar(" ab-12 "));

        verify(emisor).enviar("AB-12");
    }

    /** Comprueba una rama de validación privada por la excepción pública y la ausencia de efectos. */
    @Test
    void impideElEnvioCuandoLaValidacionInternaFalla() {
        Emisor emisor = mock(Emisor.class);

        assertThrowsExactly(IllegalArgumentException.class, () -> new Recepcion(emisor).procesar(" "));

        verifyNoInteractions(emisor);
    }

    /** Invoca un método privado de instancia por reflexión para enseñar una técnica aplicable a código legado. */
    @Test
    void invocaUnMetodoPrivadoDeInstanciaConJava() throws ReflectiveOperationException {
        var metodo = Recepcion.class.getDeclaredMethod("normalizar", String.class);
        metodo.setAccessible(true);
        var recepcion = new Recepcion(mock(Emisor.class));

        assertEquals("AB-12", metodo.invoke(recepcion, " ab-12 "));
        var error = assertThrowsExactly(InvocationTargetException.class, () -> metodo.invoke(recepcion, " "));
        assertInstanceOf(IllegalArgumentException.class, error.getCause());
    }

    /** Invoca un método privado estático por reflexión pasando null como receptor. */
    @Test
    void invocaUnMetodoPrivadoEstaticoConJava() throws ReflectiveOperationException {
        var metodo = Recepcion.class.getDeclaredMethod("esCodigoValido", String.class);
        metodo.setAccessible(true);

        assertEquals(true, metodo.invoke(null, "AB-12"));
        assertEquals(false, metodo.invoke(null, "abc"));
    }

    interface Emisor {
        String enviar(String codigo);
    }

    static final class Recepcion {
        private final Emisor emisor;

        Recepcion(Emisor emisor) {
            this.emisor = emisor;
        }

        String procesar(String entrada) {
            return emisor.enviar(normalizar(entrada));
        }

        private String normalizar(String entrada) {
            String codigo = entrada.strip().toUpperCase(Locale.ROOT);
            if (!esCodigoValido(codigo)) {
                throw new IllegalArgumentException("Código inválido");
            }
            return codigo;
        }

        private static boolean esCodigoValido(String codigo) {
            return codigo.matches("[A-Z]{2}-[0-9]{2}");
        }
    }
}

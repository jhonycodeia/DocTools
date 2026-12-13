package dev.junitguia.jupiter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.opentest4j.MultipleFailuresError;
import org.opentest4j.TestAbortedException;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertLinesMatch;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.abort;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.jupiter.api.Assumptions.assumingThat;

class AsercionesTest {

    /** Compara valores, referencias, tipos y nulos. La lambda del mensaje se evalúa al fallar. */
    @Test
    @DisplayName("Valor e identidad son comprobaciones distintas")
    void comparaValoresYReferencias() {
        List<String> original = new ArrayList<>(List.of("JUnit"));
        List<String> copia = new ArrayList<>(original);
        Object referencia = original;

        assertEquals(original, copia, () -> "La copia debe conservar los elementos");
        assertNotSame(original, copia);
        assertSame(original, referencia);
        assertInstanceOf(ArrayList.class, referencia);
        assertNotEquals(List.of("Mockito"), copia);
        assertNotNull(original.getFirst());
        assertNull(Stream.empty().findFirst().orElse(null));
        assertTrue(copia.contains("JUnit"));
        assertFalse(copia.isEmpty());
        assertEquals(0.3, 0.1 + 0.2, 1e-9);
    }

    /** Comprueba arrays por contenido, iterables en orden y líneas con expresiones regulares. */
    @Test
    void comparaColeccionesYTextoMultilinea() {
        assertArrayEquals(new int[]{2, 3}, new int[]{1 + 1, 6 / 2});
        assertIterableEquals(List.of("inicio", "fin"), List.of("inicio", "fin").reversed().reversed());
        assertLinesMatch(List.of("INICIO", "pedido-\\d+", ">> dos líneas >>", "FIN"),
                List.of("INICIO", "pedido-42", "detalle A", "detalle B", "FIN"));
    }

    /** Agrupa fallos independientes y permite revisar ambos diagnósticos en una sola ejecución. */
    @Test
    void agrupaFallosIndependientes() {
        MultipleFailuresError error = assertThrows(MultipleFailuresError.class,
                () -> assertAll("pedido",
                        () -> assertEquals("pagado", "pendiente"),
                        () -> fail("falta comprobante")));

        assertEquals(2, error.getFailures().size());
    }

    /** Recupera la excepción y su mensaje. La variante Exactamente exige la clase declarada. */
    @Test
    void verificaExcepcionesYResultados() {
        IllegalArgumentException compatible =
                assertThrows(IllegalArgumentException.class, () -> Integer.parseInt("x"));
        NumberFormatException exacta =
                assertThrowsExactly(NumberFormatException.class, () -> Integer.parseInt("x"));

        assertTrue(compatible.getMessage().contains("x"));
        assertEquals(compatible.getMessage(), exacta.getMessage());
        assertEquals(25, assertDoesNotThrow(() -> Integer.parseInt("25")));
    }

    /** Documenta el aborto de una suposición y el bloque opcional que no altera el resto del test. */
    @Test
    void usaSuposiciones() {
        assumeTrue(Runtime.version().feature() >= 21);
        assumeFalse(Boolean.parseBoolean("false"));
        var visitado = new AtomicBoolean();
        assumingThat(false, () -> visitado.set(true));
        assertFalse(visitado.get());
        assertThrows(TestAbortedException.class, () -> assumeTrue(false, "entorno no disponible"));
        assertThrows(TestAbortedException.class, () -> abort("aborto explícito"));
    }

    /** Compara el límite en el hilo actual con el preemptivo, que usa un hilo distinto. */
    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SAME_THREAD)
    void aplicaDistintosLimitesDeTiempo() {
        Thread hiloDePrueba = Thread.currentThread();
        assertSame(hiloDePrueba, assertTimeout(Duration.ofSeconds(2), Thread::currentThread));
        assertNotSame(hiloDePrueba,
                assertTimeoutPreemptively(Duration.ofSeconds(2), Thread::currentThread));
    }
}

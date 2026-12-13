package dev.junitguia.dominio.secuencia;

import java.math.BigInteger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

class FibonacciTest {

    /** Prueba el método estático directamente con los datos históricos y un valor que excede long. */
    @ParameterizedTest(name = "F({0}) = {1}")
    @CsvSource({"0, 0", "1, 1", "2, 1", "3, 2", "4, 3", "5, 5", "6, 8", "100, 354224848179261915075"})
    void calculaElTermino(int posicion, String valor) {
        assertEquals(new BigInteger(valor), Fibonacci.calcular(posicion));
    }

    /** Una posición fuera del dominio se expresa como una excepción con tipo exacto. */
    @Test
    void rechazaPosicionesNegativas() {
        assertThrowsExactly(IllegalArgumentException.class, () -> Fibonacci.calcular(-1));
    }
}

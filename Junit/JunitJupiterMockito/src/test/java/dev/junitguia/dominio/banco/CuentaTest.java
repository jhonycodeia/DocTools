package dev.junitguia.dominio.banco;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

@DisplayName("Cuenta bancaria")
class CuentaTest {

    private final Cuenta cuenta = new Cuenta("001", "Ana", new BigDecimal("1000.12345"));

    @Nested
    @DisplayName("Saldo y movimientos")
    class Movimientos {

        /** assertAll muestra juntos los errores de identidad, titular y saldo del nuevo estado. */
        @Test
        void acreditaSinMutarElEstadoOriginal() {
            Cuenta actualizada = cuenta.acreditar(new BigDecimal("100.00"));

            assertAll("datos de la cuenta tras un abono",
                    () -> assertEquals(cuenta.numero(), actualizada.numero()),
                    () -> assertEquals(cuenta.titular(), actualizada.titular()),
                    () -> assertNotSame(cuenta, actualizada),
                    () -> assertEquals(new BigDecimal("1100.12345"), actualizada.saldo()),
                    () -> assertEquals(new BigDecimal("1000.12345"), cuenta.saldo()));
        }

        /** CsvSource permite leer importe y saldo esperado como decimales escritos en texto. */
        @ParameterizedTest(name = "débito {0}, saldo {1}")
        @CsvSource({"100, 900.12345", "1000.12345, 0.00000"})
        void permiteDebitarHastaAgotarElSaldo(String monto, String saldoEsperado) {
            Cuenta actualizada = cuenta.debitar(new BigDecimal(monto));

            assertEquals(new BigDecimal(saldoEsperado), actualizada.saldo());
        }

        /** assertThrowsExactly captura la excepción de dominio para inspeccionar el mensaje. */
        @Test
        void rechazaSobregirosConElNumeroDeCuenta() {
            DineroInsuficienteException error = assertThrowsExactly(DineroInsuficienteException.class,
                    () -> cuenta.debitar(new BigDecimal("1000.12346")));

            assertEquals("Saldo insuficiente en la cuenta 001", error.getMessage());
        }
    }

    /** Los dos métodos públicos ejercitan la validación privada de importes con la misma tabla. */
    @ParameterizedTest(name = "importe inválido {0}")
    @ValueSource(strings = {"0", "0.00", "-0.01"})
    void rechazaMovimientosNoPositivos(String texto) {
        BigDecimal monto = new BigDecimal(texto);

        assertAll("reglas del importe",
                () -> assertThrowsExactly(IllegalArgumentException.class, () -> cuenta.acreditar(monto)),
                () -> assertThrowsExactly(IllegalArgumentException.class, () -> cuenta.debitar(monto)));
    }
}

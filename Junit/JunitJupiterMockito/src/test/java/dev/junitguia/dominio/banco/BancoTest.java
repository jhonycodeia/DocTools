package dev.junitguia.dominio.banco;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

class BancoTest {

    private final Cuenta origen = new Cuenta("001", "Ana", new BigDecimal("150.00"));
    private final Cuenta destino = new Cuenta("002", "Luis", new BigDecimal("150.00"));
    private final Banco banco = new Banco();

    /** Registra dos cuentas por prueba para que cada movimiento parta del mismo saldo. */
    @BeforeEach
    void registrarCuentas() {
        banco.registrar(origen);
        banco.registrar(destino);
    }

    /** Verifica el débito, el crédito y la conservación de la suma de los saldos. */
    @Test
    void transfiereEntreCuentasYConservaElTotal() {
        banco.transferir("001", "002", new BigDecimal("25.50"));

        BigDecimal saldoOrigen = banco.consultar("001").saldo();
        BigDecimal saldoDestino = banco.consultar("002").saldo();
        assertAll("resultado del traspaso",
                () -> assertEquals(new BigDecimal("124.50"), saldoOrigen),
                () -> assertEquals(new BigDecimal("175.50"), saldoDestino),
                () -> assertEquals(new BigDecimal("300.00"), saldoOrigen.add(saldoDestino)));
    }

    /** Compara los estados antes y después de fallos de saldo, destino e importe. */
    @Test
    void mantieneAmbasCuentasAnteTransferenciasInvalidas() {
        List<Cuenta> estadoInicial = banco.listar();

        assertAll("transferencias inválidas",
                () -> assertThrowsExactly(DineroInsuficienteException.class,
                        () -> banco.transferir("001", "002", new BigDecimal("150.01"))),
                () -> assertThrowsExactly(NoSuchElementException.class,
                        () -> banco.transferir("001", "003", BigDecimal.ONE)),
                () -> assertThrowsExactly(IllegalArgumentException.class,
                        () -> banco.transferir("001", "002", BigDecimal.ZERO)),
                () -> assertThrowsExactly(IllegalArgumentException.class,
                        () -> banco.transferir("001", "001", BigDecimal.ONE)),
                () -> assertEquals(estadoInicial, banco.listar()));
    }

    /** Comprueba que putIfAbsent protege el registro existente frente a un número duplicado. */
    @Test
    void rechazaUnaCuentaConNumeroDuplicado() {
        Cuenta duplicada = new Cuenta(origen.numero(), "Otra persona", BigDecimal.ONE);

        assertThrowsExactly(IllegalArgumentException.class, () -> banco.registrar(duplicada));
        assertEquals(origen, banco.consultar(origen.numero()));
    }

    /** Ejecuta transferencias concurrentes en hilos virtuales y comprueba los saldos al terminar. */
    @Test
    void aplicaTransferenciasConcurrentesSinPerderMovimientos() throws Exception {
        try (var ejecutor = Executors.newVirtualThreadPerTaskExecutor()) {
            var ida = ejecutor.submit(() -> transferirVariasVeces("001", "002", 100));
            var vuelta = ejecutor.submit(() -> transferirVariasVeces("002", "001", 60));

            ida.get(5, TimeUnit.SECONDS);
            vuelta.get(5, TimeUnit.SECONDS);
        }

        assertEquals(List.of(
                new Cuenta("001", "Ana", new BigDecimal("110.00")),
                new Cuenta("002", "Luis", new BigDecimal("190.00"))), banco.listar());
    }

    private void transferirVariasVeces(String cuentaOrigen, String cuentaDestino, int cantidad) {
        for (int movimiento = 0; movimiento < cantidad; movimiento++) {
            banco.transferir(cuentaOrigen, cuentaDestino, BigDecimal.ONE);
        }
    }
}

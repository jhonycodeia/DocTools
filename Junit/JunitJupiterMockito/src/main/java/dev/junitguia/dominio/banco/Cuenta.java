package dev.junitguia.dominio.banco;

import java.math.BigDecimal;
import java.util.Objects;

/** Estado inmutable de una cuenta. Cada operación válida devuelve su nuevo estado. */
public record Cuenta(String numero, String titular, BigDecimal saldo) {

    public Cuenta {
        Objects.requireNonNull(numero, "El número es obligatorio");
        Objects.requireNonNull(titular, "El titular es obligatorio");
        Objects.requireNonNull(saldo, "El saldo es obligatorio");
        if (numero.isBlank() || titular.isBlank() || saldo.signum() < 0) {
            throw new IllegalArgumentException("La cuenta requiere número, titular y saldo no negativo");
        }
    }

    public Cuenta acreditar(BigDecimal monto) {
        validarMonto(monto);
        return new Cuenta(numero, titular, saldo.add(monto));
    }

    public Cuenta debitar(BigDecimal monto) {
        validarMonto(monto);
        if (saldo.compareTo(monto) < 0) {
            throw new DineroInsuficienteException(numero);
        }
        return new Cuenta(numero, titular, saldo.subtract(monto));
    }

    private static void validarMonto(BigDecimal monto) {
        Objects.requireNonNull(monto, "El monto es obligatorio");
        if (monto.signum() <= 0) {
            throw new IllegalArgumentException("El monto debe ser positivo");
        }
    }
}

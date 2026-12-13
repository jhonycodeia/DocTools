package dev.junitguia.dominio.banco;

/** La cuenta de origen carece del saldo requerido para el débito. */
public class DineroInsuficienteException extends RuntimeException {

    public DineroInsuficienteException(String numeroCuenta) {
        super("Saldo insuficiente en la cuenta " + numeroCuenta);
    }
}

package dev.junitguia.dominio.banco;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

/** Registro en memoria que aplica los dos movimientos de cada transferencia dentro del mismo bloqueo. */
public class Banco {

    private final Map<String, Cuenta> cuentas = new LinkedHashMap<>();

    public synchronized void registrar(Cuenta cuenta) {
        Objects.requireNonNull(cuenta, "La cuenta es obligatoria");
        if (cuentas.putIfAbsent(cuenta.numero(), cuenta) != null) {
            throw new IllegalArgumentException("La cuenta ya existe: " + cuenta.numero());
        }
    }

    public synchronized Cuenta consultar(String numero) {
        Cuenta cuenta = cuentas.get(numero);
        if (cuenta == null) {
            throw new NoSuchElementException("Cuenta desconocida: " + numero);
        }
        return cuenta;
    }

    public synchronized List<Cuenta> listar() {
        return List.copyOf(cuentas.values());
    }

    public synchronized void transferir(String origen, String destino, BigDecimal monto) {
        if (Objects.equals(origen, destino)) {
            throw new IllegalArgumentException("El origen y el destino deben ser cuentas distintas");
        }

        Cuenta cuentaOrigen = consultar(origen);
        Cuenta cuentaDestino = consultar(destino);
        Cuenta nuevoOrigen = cuentaOrigen.debitar(monto);
        Cuenta nuevoDestino = cuentaDestino.acreditar(monto);

        cuentas.put(origen, nuevoOrigen);
        cuentas.put(destino, nuevoDestino);
    }
}

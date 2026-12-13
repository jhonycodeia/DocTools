package dev.junitguia.dominio.secuencia;

import java.math.BigInteger;

/** Secuencia de Fibonacci con F(0) = 0 y F(1) = 1. */
public final class Fibonacci {

    private Fibonacci() {
    }

    public static BigInteger calcular(int posicion) {
        if (posicion < 0) {
            throw new IllegalArgumentException("La posición debe ser no negativa");
        }

        BigInteger actual = BigInteger.ZERO;
        BigInteger siguiente = BigInteger.ONE;
        for (int indice = 0; indice < posicion; indice++) {
            BigInteger suma = actual.add(siguiente);
            actual = siguiente;
            siguiente = suma;
        }
        return actual;
    }
}

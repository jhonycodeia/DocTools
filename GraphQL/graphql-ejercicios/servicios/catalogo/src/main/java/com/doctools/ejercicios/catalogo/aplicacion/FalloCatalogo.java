package com.doctools.ejercicios.catalogo.aplicacion;

/** Fallo esperado del caso de uso. El adaptador decide cómo exponerlo. */
public final class FalloCatalogo extends RuntimeException {
    public enum Codigo {
        ENTRADA_INVALIDA, NO_ENCONTRADO, CONFLICTO, DEPENDENCIA_NO_DISPONIBLE
    }

    private final Codigo codigo;

    public FalloCatalogo(Codigo codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public Codigo codigo() {
        return codigo;
    }
}

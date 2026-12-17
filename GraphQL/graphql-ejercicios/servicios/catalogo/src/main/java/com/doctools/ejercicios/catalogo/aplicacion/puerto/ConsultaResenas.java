package com.doctools.ejercicios.catalogo.aplicacion.puerto;

/** Contrato mínimo que necesita el catálogo del servicio remoto de reseñas. */
@FunctionalInterface
public interface ConsultaResenas {
    int contar(String libroId);
}

package com.doctools.ejercicios.catalogo.aplicacion.puerto;

import com.doctools.ejercicios.catalogo.dominio.CambioLibro;

/** Dependencia de salida para publicar después de guardar un cambio. */
@FunctionalInterface
public interface PublicacionCambios {
    void publicar(CambioLibro cambio);
}

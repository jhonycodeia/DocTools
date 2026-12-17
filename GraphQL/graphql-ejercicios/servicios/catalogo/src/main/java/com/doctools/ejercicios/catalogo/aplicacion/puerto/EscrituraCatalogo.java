package com.doctools.ejercicios.catalogo.aplicacion.puerto;

import com.doctools.ejercicios.catalogo.dominio.Libro;

/** Los adaptadores garantizan que las comprobaciones sean atómicas. */
public interface EscrituraCatalogo {
    boolean insertar(Libro libro);
    boolean reemplazar(Libro libro, int versionEsperada);
}

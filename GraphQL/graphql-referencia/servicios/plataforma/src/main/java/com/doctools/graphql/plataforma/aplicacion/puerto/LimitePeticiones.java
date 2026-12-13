package com.doctools.graphql.plataforma.aplicacion.puerto;

/** Decide cuántas operaciones puede comenzar una identidad dentro de una ventana. */
@FunctionalInterface
public interface LimitePeticiones {

    boolean admitir(String identidad);
}

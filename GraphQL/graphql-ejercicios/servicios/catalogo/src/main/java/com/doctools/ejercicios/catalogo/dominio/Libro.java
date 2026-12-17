package com.doctools.ejercicios.catalogo.dominio;

import java.time.LocalDate;

/** La versión permite rechazar escrituras basadas en información antigua. */
public record Libro(String id, String isbn, String titulo, String sinopsis, Genero genero,
                   LocalDate publicado, String autorId, int version) {

    public Libro editar(String tituloNuevo, String sinopsisNueva) {
        return new Libro(id, isbn, tituloNuevo, sinopsisNueva, genero, publicado, autorId, version + 1);
    }
}

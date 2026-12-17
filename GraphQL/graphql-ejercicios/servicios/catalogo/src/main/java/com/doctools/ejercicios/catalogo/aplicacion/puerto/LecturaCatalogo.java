package com.doctools.ejercicios.catalogo.aplicacion.puerto;

import com.doctools.ejercicios.catalogo.dominio.Autor;
import com.doctools.ejercicios.catalogo.dominio.Genero;
import com.doctools.ejercicios.catalogo.dominio.Libro;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Consultas que el catálogo necesita de cualquier almacenamiento. */
public interface LecturaCatalogo {
    Optional<Libro> porId(String id);
    Optional<Libro> porIsbn(String isbn);
    Map<String, Libro> librosPorIds(Collection<String> ids);
    List<Libro> despuesDe(String id, Genero genero, int limite);
    Map<String, Autor> autoresPorIds(Collection<String> ids);
}

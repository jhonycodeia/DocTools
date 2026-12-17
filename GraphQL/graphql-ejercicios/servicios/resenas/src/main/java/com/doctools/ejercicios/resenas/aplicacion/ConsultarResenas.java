package com.doctools.ejercicios.resenas.aplicacion;

import com.doctools.ejercicios.resenas.dominio.Resena;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Define qué devuelve una consulta cuando un libro carece de reseñas. */
public record ConsultarResenas(LecturaResenas lectura) {
    public Resena porId(String id) {
        return lectura.porId(id).orElse(null);
    }

    public int contar(String libro) {
        return porLibros(List.of(libro)).getOrDefault(libro, List.of()).size();
    }

    public Map<String, List<Resena>> porLibros(Collection<String> libros) {
        return lectura.porLibros(libros);
    }
}

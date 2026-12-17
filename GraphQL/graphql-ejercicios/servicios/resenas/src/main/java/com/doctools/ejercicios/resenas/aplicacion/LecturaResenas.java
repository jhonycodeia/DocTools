package com.doctools.ejercicios.resenas.aplicacion;

import com.doctools.ejercicios.resenas.dominio.Resena;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Consultas que requiere el subgrafo de reseñas. */
public interface LecturaResenas {
    Optional<Resena> porId(String id);
    Map<String, List<Resena>> porLibros(Collection<String> ids);
}

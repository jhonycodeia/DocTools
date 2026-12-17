package com.doctools.ejercicios.resenas.infraestructura;

import com.doctools.ejercicios.resenas.aplicacion.LecturaResenas;
import com.doctools.ejercicios.resenas.dominio.Resena;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

/** Datos didácticos del subgrafo de reseñas, independientes del catálogo. */
@Repository
class ResenasEnMemoria implements LecturaResenas {
    private final List<Resena> resenas = List.of(
            new Resena("r-01", "l-01", 5, "Ejemplos claros"),
            new Resena("r-02", "l-01", 4, "Buena referencia"),
            new Resena("r-03", "l-03", 5, "Casos realistas"));

    @Override
    public Optional<Resena> porId(String id) {
        return resenas.stream().filter(resena -> resena.id().equals(id)).findFirst();
    }

    @Override
    public Map<String, List<Resena>> porLibros(Collection<String> ids) {
        return resenas.stream().filter(resena -> ids.contains(resena.libroId()))
                .collect(Collectors.groupingBy(Resena::libroId));
    }
}

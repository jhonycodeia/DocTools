package com.doctools.ejercicios.resenas.adaptador.graphql;

import com.doctools.ejercicios.resenas.aplicacion.ConsultarResenas;
import com.doctools.ejercicios.resenas.dominio.Resena;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.graphql.data.federation.EntityMapping;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller
public class ResenasGraphQl {
    private final ConsultarResenas consultar;

    public ResenasGraphQl(ConsultarResenas consultar) {
        this.consultar = consultar;
    }

    @QueryMapping
    Resena resena(@Argument String id) {
        return consultar.porId(id);
    }

    @QueryMapping
    int contarResenas(@Argument String libroId) {
        return consultar.contar(libroId);
    }

    @EntityMapping("Libro")
    Libro libro(@Argument String id) {
        return new Libro(id);
    }

    @SchemaMapping(typeName = "Resena", field = "libro")
    Libro referencia(Resena resena) {
        return new Libro(resena.libroId());
    }

    @BatchMapping(typeName = "Libro", field = "resenas", maxBatchSize = 20)
    Map<Libro, List<Resena>> resenas(List<Libro> libros) {
        Map<String, List<Resena>> agrupadas = consultar.porLibros(libros.stream().map(Libro::id).toList());
        return libros.stream().distinct().collect(Collectors.toMap(libro -> libro,
                libro -> agrupadas.getOrDefault(libro.id(), List.of())));
    }

    /** Representación local mínima de una entidad que posee otro servicio. */
    public record Libro(String id) {}
}

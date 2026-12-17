package com.doctools.ejercicios.catalogo.infraestructura.datos;

import com.doctools.ejercicios.catalogo.aplicacion.puerto.EscrituraCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.puerto.LecturaCatalogo;
import com.doctools.ejercicios.catalogo.dominio.Autor;
import com.doctools.ejercicios.catalogo.dominio.Genero;
import com.doctools.ejercicios.catalogo.dominio.Libro;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/** Adaptador local reproducible con las mismas semillas que la migración de PostgreSQL. */
@Repository
@Profile("!postgres")
public class CatalogoEnMemoria implements LecturaCatalogo, EscrituraCatalogo {
    private final Map<String, Autor> autores = Map.of(
            "a-01", new Autor("a-01", "Ada Salas"),
            "a-02", new Autor("a-02", "Luis Rivera"));

    private final Map<String, Libro> libros = new HashMap<>(Map.of(
            "l-01", new Libro("l-01", "9780000000001", "GraphQL práctico", "Contratos y resolvers",
                    Genero.TECNOLOGIA, LocalDate.parse("2025-04-03"), "a-01", 0),
            "l-02", new Libro("l-02", "9780000000002", "La ciudad de papel", null,
                    Genero.FICCION, LocalDate.parse("2024-06-10"), "a-02", 0),
            "l-03", new Libro("l-03", "9780000000003", "Servicios componibles", "Arquitectura distribuida",
                    Genero.TECNOLOGIA, LocalDate.parse("2026-01-15"), "a-01", 0)));

    @Override
    public synchronized Optional<Libro> porId(String id) {
        return Optional.ofNullable(libros.get(id));
    }

    @Override
    public synchronized Optional<Libro> porIsbn(String isbn) {
        return libros.values().stream().filter(libro -> libro.isbn().equals(isbn)).findFirst();
    }

    @Override
    public synchronized Map<String, Libro> librosPorIds(Collection<String> ids) {
        return seleccionar(libros, ids);
    }

    @Override
    public synchronized List<Libro> despuesDe(String id, Genero genero, int limite) {
        return libros.values().stream()
                .filter(libro -> id == null || libro.id().compareTo(id) > 0)
                .filter(libro -> genero == null || libro.genero() == genero)
                .sorted(Comparator.comparing(Libro::id))
                .limit(limite)
                .toList();
    }

    @Override
    public Map<String, Autor> autoresPorIds(Collection<String> ids) {
        return seleccionar(autores, ids);
    }

    @Override
    public synchronized boolean insertar(Libro libro) {
        if (libros.containsKey(libro.id()) || porIsbn(libro.isbn()).isPresent()) {
            return false;
        }
        libros.put(libro.id(), libro);
        return true;
    }

    @Override
    public synchronized boolean reemplazar(Libro libro, int versionEsperada) {
        Libro actual = libros.get(libro.id());
        if (actual == null || actual.version() != versionEsperada) {
            return false;
        }
        libros.put(libro.id(), libro);
        return true;
    }

    private static <T> Map<String, T> seleccionar(Map<String, T> origen, Collection<String> ids) {
        Map<String, T> resultado = new HashMap<>();
        ids.forEach(id -> {
            if (origen.containsKey(id)) {
                resultado.put(id, origen.get(id));
            }
        });
        return resultado;
    }
}

package dev.junitguia.dominio.examen;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/** Coordina la búsqueda de cabeceras y la carga diferida de preguntas. */
public class ServicioExamenes {

    private final RepositorioExamenes examenes;
    private final RepositorioPreguntas preguntas;

    public ServicioExamenes(RepositorioExamenes examenes, RepositorioPreguntas preguntas) {
        this.examenes = Objects.requireNonNull(examenes);
        this.preguntas = Objects.requireNonNull(preguntas);
    }

    public Optional<Examen> buscarPorNombre(String fragmento) {
        String normalizado = Objects.requireNonNull(fragmento, "El texto de búsqueda es obligatorio")
                .strip()
                .toLowerCase(Locale.ROOT);
        if (normalizado.isEmpty()) {
            throw new IllegalArgumentException("El texto de búsqueda no puede estar vacío");
        }

        return examenes.listarResumenes().stream()
                .filter(examen -> examen.nombre().toLowerCase(Locale.ROOT).contains(normalizado))
                .findFirst();
    }

    public Optional<Examen> buscarConPreguntas(String fragmento) {
        return buscarPorNombre(fragmento)
                .map(examen -> new Examen(examen.id(), examen.nombre(), preguntas.listarPorExamen(examen.id())));
    }

    public Examen guardar(Examen examen) {
        return examenes.guardar(examen);
    }
}

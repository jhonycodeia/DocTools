package dev.junitguia.dominio.examen;

import java.util.List;
import java.util.Objects;

/** Un examen inmutable. El identificador es nulo mientras el examen sea un borrador. */
public record Examen(Long id, String nombre, List<String> preguntas) {

    public Examen {
        if (id != null && id <= 0) {
            throw new IllegalArgumentException("El identificador debe ser positivo");
        }
        if (Objects.requireNonNull(nombre, "El nombre es obligatorio").isBlank()) {
            throw new IllegalArgumentException("El nombre del examen no puede estar vacío");
        }
        preguntas = List.copyOf(preguntas);
    }
}

package dev.junitguia.dominio.examen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Implementa ambos contratos con una colección local y asigna identificadores a los borradores. */
public class RepositorioExamenesEnMemoria implements RepositorioExamenes, RepositorioPreguntas {

    private final Map<Long, Examen> examenes = new LinkedHashMap<>();
    private long ultimoId;

    @Override
    public synchronized List<Examen> listarResumenes() {
        return examenes.values().stream()
                .map(examen -> new Examen(examen.id(), examen.nombre(), List.of()))
                .toList();
    }

    @Override
    public synchronized Examen guardar(Examen examen) {
        long id = examen.id() == null ? Math.incrementExact(ultimoId) : examen.id();
        Examen guardado = new Examen(id, examen.nombre(), examen.preguntas());
        examenes.put(id, guardado);
        ultimoId = Math.max(ultimoId, id);
        return guardado;
    }

    @Override
    public synchronized List<String> listarPorExamen(long idExamen) {
        return Optional.ofNullable(examenes.get(idExamen)).map(Examen::preguntas).orElseGet(List::of);
    }
}

package dev.junitguia.dominio.examen;

import java.util.List;

/** Contrato para cargar las preguntas de un examen persistido. */
public interface RepositorioPreguntas {

    List<String> listarPorExamen(long idExamen);
}

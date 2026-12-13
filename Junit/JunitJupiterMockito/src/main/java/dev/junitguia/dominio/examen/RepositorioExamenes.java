package dev.junitguia.dominio.examen;

import java.util.List;

/** Contrato de lectura de cabeceras y persistencia de exámenes completos. */
public interface RepositorioExamenes {

    /** Devuelve cabeceras de exámenes persistidos con sus identificadores asignados. */
    List<Examen> listarResumenes();

    Examen guardar(Examen examen);
}

package com.doctools.graphql.plataforma.aplicacion.puerto;

import java.util.Optional;

/** Puerto de almacenamiento temporal para los textos APQ que se aprenden durante la ejecución. */
public interface DocumentosAprendidos {
    Optional<String> buscar(String hash);

    void guardar(String hash, String texto);
}

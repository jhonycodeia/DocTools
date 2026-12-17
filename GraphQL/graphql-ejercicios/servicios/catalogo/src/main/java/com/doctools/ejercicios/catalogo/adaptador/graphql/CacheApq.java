package com.doctools.ejercicios.catalogo.adaptador.graphql;

import graphql.ExecutionInput;
import graphql.execution.preparsed.PreparsedDocumentEntry;
import graphql.execution.preparsed.persisted.PersistedQueryCache;
import graphql.execution.preparsed.persisted.PersistedQueryCacheMiss;
import graphql.execution.preparsed.persisted.PersistedQueryIdInvalid;
import graphql.execution.preparsed.persisted.PersistedQueryNotFound;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static graphql.execution.preparsed.persisted.PersistedQuerySupport.PERSISTED_QUERY_MARKER;

/** Guarda documentos válidos por hash con un máximo fijo y desalojo por uso reciente. */
public final class CacheApq implements PersistedQueryCache {
    private static final int CAPACIDAD = 128;
    private static final int LONGITUD_MAXIMA = 10_000;
    private final Map<Object, Documento> entradas = new LinkedHashMap<>(16, 0.75f, true);

    @Override
    public CompletableFuture<PreparsedDocumentEntry> getPersistedQueryDocumentAsync(
            Object id, ExecutionInput entrada, PersistedQueryCacheMiss cargar) {
        String documento = entrada.getQuery();
        boolean soloHash = documento.isBlank() || PERSISTED_QUERY_MARKER.equals(documento);
        synchronized (entradas) {
            Documento existente = entradas.get(id);
            if (existente != null) {
                if (!soloHash && !existente.texto().equals(documento)) {
                    throw new PersistedQueryIdInvalid(id);
                }
                return CompletableFuture.completedFuture(existente.parseado());
            }
        }
        if (soloHash) {
            throw new PersistedQueryNotFound(id);
        }
        // ApolloPersistedQuerySupport valida SHA-256 al llamar a esta función.
        PreparsedDocumentEntry parseada = cargar.apply(documento);
        if (!parseada.hasErrors() && documento.length() <= LONGITUD_MAXIMA) {
            synchronized (entradas) {
                entradas.put(id, new Documento(documento, parseada));
                if (entradas.size() > CAPACIDAD) {
                    entradas.remove(entradas.keySet().iterator().next());
                }
            }
        }
        return CompletableFuture.completedFuture(parseada);
    }

    private record Documento(String texto, PreparsedDocumentEntry parseado) {}
}

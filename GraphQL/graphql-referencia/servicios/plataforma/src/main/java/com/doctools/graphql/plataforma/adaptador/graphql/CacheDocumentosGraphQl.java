package com.doctools.graphql.plataforma.adaptador.graphql;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import graphql.ExecutionInput;
import graphql.execution.preparsed.PreparsedDocumentEntry;
import graphql.execution.preparsed.PreparsedDocumentProvider;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/** Reutiliza el AST validado por esquema. Cada petición conserva identidad, variables y resultado propios. */
public final class CacheDocumentosGraphQl implements PreparsedDocumentProvider {
    private final Cache<String, PreparsedDocumentEntry> documentos =
            Caffeine.newBuilder()
                    .maximumWeight(8 * 1024 * 1024)
                    .weigher((String texto, PreparsedDocumentEntry entrada) -> 256 + 8 * texto.length())
                    .expireAfterAccess(Duration.ofMinutes(15))
                    .build();

    @Override
    public CompletableFuture<PreparsedDocumentEntry> getDocumentAsync(
            ExecutionInput entrada, Function<ExecutionInput, PreparsedDocumentEntry> parsearYValidar) {
        var previo = documentos.getIfPresent(entrada.getQuery());
        if (previo != null) {
            return CompletableFuture.completedFuture(previo);
        }
        var documento = parsearYValidar.apply(entrada);
        if (!documento.hasErrors()) {
            documentos.put(entrada.getQuery(), documento);
        }
        return CompletableFuture.completedFuture(documento);
    }
}

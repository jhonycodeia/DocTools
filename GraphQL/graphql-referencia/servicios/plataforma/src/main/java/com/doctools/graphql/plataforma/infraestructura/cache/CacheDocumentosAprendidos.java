package com.doctools.graphql.plataforma.infraestructura.cache;

import com.doctools.graphql.plataforma.aplicacion.puerto.DocumentosAprendidos;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import java.time.Duration;
import java.util.Optional;

/** Adaptador temporal para APQ normal: limita memoria y caduca textos no aprobados por despliegue. */
public final class CacheDocumentosAprendidos implements DocumentosAprendidos {
    private final Cache<String, String> cache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(30))
            .maximumWeight(8 * 1024 * 1024)
            .weigher((String hash, String texto) -> 128 + 2 * texto.length())
            .build();

    @Override
    public Optional<String> buscar(String hash) {
        return Optional.ofNullable(cache.getIfPresent(hash));
    }

    @Override
    public void guardar(String hash, String texto) {
        cache.put(hash, texto);
    }
}

package com.doctools.graphql.plataforma.infraestructura.cache;

/** Registra el tipo concreto de una caché de lectura para serializar JSON en Redis. */
public record CacheDatos(String nombre, Class<?> tipo) {
}

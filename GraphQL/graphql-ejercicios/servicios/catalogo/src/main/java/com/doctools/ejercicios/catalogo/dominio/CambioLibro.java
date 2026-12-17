package com.doctools.ejercicios.catalogo.dominio;

/** El evento incluye el estado guardado y la operación que lo originó. */
public record CambioLibro(String tipo, Libro libro) {}

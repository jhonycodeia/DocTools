package com.doctools.ejercicios.resenas.dominio;

/** Se guarda únicamente el ID del libro, que pertenece a otro servicio. */
public record Resena(String id, String libroId, int estrellas, String comentario) {}

package dev.mascotas.crud;

/**
 * Representación inmutable de una mascota almacenada.
 *
 * @param id identificador asignado por el servidor
 * @param nombre nombre visible
 * @param especie categoría de la mascota
 * @param edad edad en años
 * @param adoptada estado de adopción
 */
public record Mascota(long id, String nombre, Especie especie, int edad, boolean adoptada) {
}

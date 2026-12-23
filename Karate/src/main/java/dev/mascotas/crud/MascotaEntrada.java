package dev.mascotas.crud;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo completo requerido en POST y PUT.
 *
 * @param nombre nombre de 1 a 60 caracteres
 * @param especie categoría registrada
 * @param edad edad en años, de 0 a 100
 * @param adoptada estado de adopción
 */
public record MascotaEntrada(
        @NotBlank @Size(max = 60) String nombre,
        @NotNull Especie especie,
        @NotNull @Min(0) @Max(100) Integer edad,
        @NotNull Boolean adoptada) {

    /**
     * Construye la representación almacenada con un identificador asignado.
     *
     * @param id identificador de la mascota
     * @return recurso completo
     */
    Mascota conId(long id) {
        return new Mascota(id, nombre, especie, edad, adoptada);
    }
}

package dev.mascotas.crud;

import java.net.URI;
import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Ejercicio de diseño de recursos REST con Spring MVC. */
@RestController
@RequestMapping("/api/mascotas")
public class MascotasController {

    private final MascotasService mascotas;

    /**
     * Conecta el contrato HTTP al servicio de mascotas.
     *
     * @param mascotas servicio del catálogo
     */
    public MascotasController(MascotasService mascotas) {
        this.mascotas = mascotas;
    }

    /**
     * Lista recursos. Spring MVC también resuelve HEAD y OPTIONS para la colección.
     *
     * @param especie categoría opcional
     * @param adoptada estado de adopción opcional
     * @param nombre fragmento de nombre opcional
     * @return resultados de la búsqueda
     */
    @GetMapping
    public List<Mascota> listar(@RequestParam(required = false) Especie especie,
                                @RequestParam(required = false) Boolean adoptada,
                                @RequestParam(required = false) String nombre) {
        return mascotas.listar(especie, adoptada, nombre);
    }

    /**
     * Crea un recurso y devuelve su URI relativa en Location.
     *
     * @param entrada representación de creación
     * @return respuesta 201 con la mascota creada
     */
    @PostMapping
    public ResponseEntity<Mascota> crear(@Valid @RequestBody MascotaEntrada entrada) {
        Mascota mascota = mascotas.crear(entrada);
        return ResponseEntity.created(URI.create("/api/mascotas/" + mascota.id())).body(mascota);
    }

    /**
     * Consulta una mascota. Spring MVC también resuelve HEAD y OPTIONS para esta ruta.
     *
     * @param id identificador
     * @return recurso solicitado
     */
    @GetMapping("/{id}")
    public Mascota obtener(@PathVariable long id) {
        return mascotas.obtener(id);
    }

    /**
     * Reemplaza los datos de una mascota.
     *
     * @param id identificador
     * @param entrada cuerpo completo
     * @return recurso actualizado
     */
    @PutMapping("/{id}")
    public Mascota reemplazar(@PathVariable long id, @Valid @RequestBody MascotaEntrada entrada) {
        return mascotas.reemplazar(id, entrada);
    }

    /**
     * Actualiza solo los campos enviados como objeto JSON.
     *
     * @param id identificador
     * @param cambios propiedades a actualizar
     * @return recurso actualizado
     */
    @PatchMapping("/{id}")
    public Mascota modificar(@PathVariable long id, @RequestBody Map<String, Object> cambios) {
        return mascotas.modificar(id, cambios);
    }

    /**
     * Elimina un recurso existente.
     *
     * @param id identificador
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable long id) {
        mascotas.eliminar(id);
    }
}

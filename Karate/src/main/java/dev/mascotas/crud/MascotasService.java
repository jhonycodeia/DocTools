package dev.mascotas.crud;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Ejercicio de almacenamiento en memoria con actualizaciones atómicas por identificador. */
@Service
public class MascotasService {

    private final Map<Long, Mascota> mascotas = new ConcurrentHashMap<>();
    private final AtomicLong secuencia = new AtomicLong();
    private final Validator validator;

    /**
     * Recibe el mismo validador que Spring MVC aplica a los cuerpos completos.
     *
     * @param validator validador de Bean Validation
     */
    public MascotasService(Validator validator) {
        this.validator = validator;
    }

    /**
     * Busca y ordena por identificador las mascotas que cumplen los filtros enviados.
     *
     * @param especie filtro opcional por categoría
     * @param adoptada filtro opcional por estado de adopción
     * @param nombre fragmento de nombre opcional
     * @return resultados ordenados
     */
    public List<Mascota> listar(Especie especie, Boolean adoptada, String nombre) {
        String filtroNombre = nombre == null ? "" : nombre.toLowerCase(Locale.ROOT);
        return mascotas.values().stream()
                .filter(mascota -> especie == null || mascota.especie() == especie)
                .filter(mascota -> adoptada == null || mascota.adoptada() == adoptada)
                .filter(mascota -> mascota.nombre().toLowerCase(Locale.ROOT).contains(filtroNombre))
                .sorted(Comparator.comparingLong(Mascota::id))
                .toList();
    }

    /**
     * Crea una mascota con un identificador nuevo.
     *
     * @param entrada datos validados
     * @return mascota creada
     */
    public Mascota crear(MascotaEntrada entrada) {
        Mascota mascota = entrada.conId(secuencia.incrementAndGet());
        mascotas.put(mascota.id(), mascota);
        return mascota;
    }

    /**
     * Recupera una mascota o genera un 404.
     *
     * @param id identificador
     * @return mascota almacenada
     */
    public Mascota obtener(long id) {
        Mascota mascota = mascotas.get(id);
        if (mascota == null) {
            throw inexistente(id);
        }
        return mascota;
    }

    /**
     * Reemplaza el cuerpo completo de una mascota existente.
     *
     * @param id identificador
     * @param entrada datos validados
     * @return mascota actualizada
     */
    public Mascota reemplazar(long id, MascotaEntrada entrada) {
        Mascota actualizada = mascotas.computeIfPresent(id, (clave, anterior) -> entrada.conId(clave));
        if (actualizada == null) {
            throw inexistente(id);
        }
        return actualizada;
    }

    /**
     * Aplica un objeto parcial y valida el resultado antes de guardarlo.
     *
     * @param id identificador
     * @param cambios propiedades que deben cambiar
     * @return mascota actualizada
     */
    public Mascota modificar(long id, Map<String, Object> cambios) {
        Mascota mascota = mascotas.computeIfPresent(id, (clave, anterior) -> aplicar(anterior, cambios));
        if (mascota == null) {
            throw inexistente(id);
        }
        return mascota;
    }

    /**
     * Elimina una mascota existente o genera un 404.
     *
     * @param id identificador
     */
    public void eliminar(long id) {
        if (mascotas.remove(id) == null) {
            throw inexistente(id);
        }
    }

    /** Conserva los valores omitidos y rechaza null, claves desconocidas y tipos incorrectos. */
    private Mascota aplicar(Mascota anterior, Map<String, Object> cambios) {
        String nombre = anterior.nombre();
        Especie especie = anterior.especie();
        int edad = anterior.edad();
        boolean adoptada = anterior.adoptada();

        for (var cambio : cambios.entrySet()) {
            String campo = cambio.getKey();
            Object valor = cambio.getValue();
            switch (campo) {
                case "nombre" -> nombre = exigirTipo(campo, valor, String.class);
                case "especie" -> especie = convertirEspecie(valor);
                case "edad" -> edad = exigirTipo(campo, valor, Integer.class);
                case "adoptada" -> adoptada = exigirTipo(campo, valor, Boolean.class);
                default -> throw peticionIncorrecta("Campo no editable: " + campo);
            }
        }

        var entrada = new MascotaEntrada(nombre, especie, edad, adoptada);
        var errores = validator.validate(entrada);
        if (!errores.isEmpty()) {
            throw peticionIncorrecta("Valor inválido para " + errores.iterator().next().getPropertyPath());
        }
        return entrada.conId(anterior.id());
    }

    /** Interpreta la categoría enviada como texto en PATCH. */
    private Especie convertirEspecie(Object valor) {
        String categoria = exigirTipo("especie", valor, String.class);
        try {
            return Especie.valueOf(categoria);
        } catch (IllegalArgumentException error) {
            throw peticionIncorrecta("Especie inválida");
        }
    }

    /** Verifica el tipo JSON de una propiedad modificada. */
    private static <T> T exigirTipo(String campo, Object valor, Class<T> tipo) {
        if (!tipo.isInstance(valor)) {
            throw peticionIncorrecta("Tipo inválido para " + campo);
        }
        return tipo.cast(valor);
    }

    /** Crea el error HTTP para una mascota ausente. */
    private static ResponseStatusException inexistente(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Mascota " + id + " no encontrada");
    }

    /** Crea el error HTTP para un PATCH inválido. */
    private static ResponseStatusException peticionIncorrecta(String mensaje) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }
}

package dev.junitguia.dominio.examen;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

class RepositorioExamenesEnMemoriaTest {

    private final RepositorioExamenesEnMemoria repositorio = new RepositorioExamenesEnMemoria();
    private final ServicioExamenes servicio = new ServicioExamenes(repositorio, repositorio);

    /** Prueba el servicio con un repositorio funcional en memoria y recupera las preguntas guardadas. */
    @Test
    void registraYRecuperaUnExamenConPreguntas() {
        var matematicas = new Examen(5L, "Matemáticas", List.of("aritmética"));
        repositorio.guardar(matematicas);

        Examen fisica = servicio.guardar(new Examen(null, "Física", List.of("energía")));

        assertAll("persistencia en memoria",
                () -> assertEquals(new Examen(6L, "Física", List.of("energía")), fisica),
                () -> assertEquals(fisica, servicio.buscarConPreguntas("física").orElseThrow()),
                () -> assertEquals(new Examen(6L, "Física", List.of()),
                        servicio.buscarPorNombre("física").orElseThrow()),
                () -> assertEquals(matematicas, servicio.buscarConPreguntas("matemáticas").orElseThrow()));
    }

    /** Usar el ID existente actualiza el registro y mantiene la asignación de nuevos identificadores. */
    @Test
    void actualizaLasPreguntasDelExamenExistente() {
        servicio.guardar(new Examen(5L, "Matemáticas", List.of("aritmética")));
        var actualizado = new Examen(5L, "Matemáticas", List.of("integrales"));

        servicio.guardar(actualizado);

        assertEquals(actualizado, servicio.buscarConPreguntas("matemáticas").orElseThrow());
        assertEquals(1, repositorio.listarResumenes().size());
        assertEquals(6L, servicio.guardar(new Examen(null, "Lenguaje", List.of())).id());
    }

    /** List.copyOf protege las preguntas persistidas ante cambios de la lista original y de la devuelta. */
    @Test
    void protegeLasPreguntasDeModificacionesFueraDelModelo() {
        var preguntas = new ArrayList<>(List.of("derivadas"));
        servicio.guardar(new Examen(5L, "Matemáticas", preguntas));
        preguntas.add("historia");

        List<String> persistidas = repositorio.listarPorExamen(5L);

        assertEquals(List.of("derivadas"), persistidas);
        assertThrowsExactly(UnsupportedOperationException.class, () -> persistidas.add("integrales"));
    }

    /** Los identificadores fuera de rango se rechazan al construir el examen. */
    @ParameterizedTest
    @ValueSource(longs = {Long.MIN_VALUE, -5L, 0L})
    void rechazaIdentificadoresPersistidosNoPositivos(long id) {
        assertThrowsExactly(IllegalArgumentException.class, () -> new Examen(id, "Matemáticas", List.of()));
    }
}

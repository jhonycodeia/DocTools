package dev.junitguia.dominio.examen;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class ServicioExamenesTest {

    private static final Examen MATEMATICAS = new Examen(5L, "Matemáticas", List.of());
    private static final Examen LENGUAJE = new Examen(6L, "Lenguaje", List.of());
    private static final Examen HISTORIA = new Examen(7L, "Historia", List.of());
    private static final List<String> PREGUNTAS = List.of("aritmética", "integrales", "derivadas");

    @Mock
    private RepositorioExamenes examenes;

    @Mock
    private RepositorioPreguntas preguntas;

    @InjectMocks
    private ServicioExamenes servicio;

    @Captor
    private ArgumentCaptor<Examen> examenGuardado;

    /** Verifica el resultado y el orden en que el servicio pide cabeceras y preguntas. */
    @Test
    void cargaPreguntasConElIdentificadorDelExamenEncontrado() {
        given(examenes.listarResumenes()).willReturn(List.of(MATEMATICAS, LENGUAJE, HISTORIA));
        given(preguntas.listarPorExamen(5L)).willReturn(PREGUNTAS);

        Examen encontrado = servicio.buscarConPreguntas("  MATEMÁTICAS ").orElseThrow();

        assertEquals(new Examen(5L, "Matemáticas", PREGUNTAS), encontrado);
        var orden = inOrder(examenes, preguntas);
        orden.verify(examenes).listarResumenes();
        orden.verify(preguntas).listarPorExamen(5L);
        verifyNoMoreInteractions(examenes, preguntas);
    }

    /** Una búsqueda de cabecera devuelve el primer nombre que contiene el fragmento. */
    @Test
    void buscaSoloElResumenPorNombreParcial() {
        given(examenes.listarResumenes()).willReturn(List.of(MATEMATICAS, LENGUAJE, HISTORIA));

        assertEquals(LENGUAJE, servicio.buscarPorNombre("guaje").orElseThrow());
        verifyNoInteractions(preguntas);
    }

    /** verifyNoInteractions protege contra consultas de preguntas sin un examen asociado. */
    @Test
    void omiteLaCargaDePreguntasCuandoNoHayCoincidencia() {
        given(examenes.listarResumenes()).willReturn(List.of(MATEMATICAS, LENGUAJE, HISTORIA));

        assertTrue(servicio.buscarConPreguntas("física").isEmpty());
        verifyNoInteractions(preguntas);
    }

    /** ArgumentCaptor comprueba el borrador enviado y willAnswer simula la asignación de ID. */
    @Test
    void guardaElAgregadoCompletoYDevuelveElIdentificadorAsignado() {
        var borrador = new Examen(null, "Física", List.of("movimiento", "energía"));
        given(examenes.guardar(any(Examen.class))).willAnswer(invocacion -> {
            Examen recibido = invocacion.getArgument(0);
            return new Examen(8L, recibido.nombre(), recibido.preguntas());
        });

        Examen guardado = servicio.guardar(borrador);

        then(examenes).should().guardar(examenGuardado.capture());
        assertEquals(borrador, examenGuardado.getValue());
        assertEquals(new Examen(8L, "Física", borrador.preguntas()), guardado);
    }

    /** willThrow permite verificar que el servicio entrega el fallo de persistencia al llamador. */
    @Test
    void propagaElErrorDelRepositorio() {
        var borrador = new Examen(null, "Física", List.of("movimiento"));
        var falla = new IllegalStateException("persistencia no disponible");
        given(examenes.guardar(borrador)).willThrow(falla);

        assertSame(falla, assertThrowsExactly(IllegalStateException.class, () -> servicio.guardar(borrador)));
        verifyNoInteractions(preguntas);
    }

    /** Verifica que una búsqueda vacía se rechaza antes de consultar cualquier repositorio. */
    @Test
    void rechazaUnFragmentoVacio() {
        assertThrowsExactly(IllegalArgumentException.class, () -> servicio.buscarPorNombre("   "));
        verifyNoInteractions(examenes, preguntas);
    }
}

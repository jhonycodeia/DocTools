package dev.junitguia.mockito;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@MockitoSettings(strictness = Strictness.STRICT_STUBS)
class AnotacionesMockitoTest {
    // Un tipo distinto evita que este mock compita con el repositorio de @InjectMocks.
    private final IntSupplier proveedorDeId;

    @Mock(name = "repositorioDeExamenes")
    private RepositorioExamenes repositorio;

    @Mock
    private Bitacora bitacora;

    @Spy
    private List<String> preguntas = new ArrayList<>();

    @Captor
    private org.mockito.ArgumentCaptor<List<String>> preguntasCapturadas;

    @InjectMocks
    private ServicioExamenes servicio;

    AnotacionesMockitoTest(@Mock IntSupplier proveedorDeId) {
        this.proveedorDeId = proveedorDeId;
    }

    /** Combina un stub, el estado real de un spy y el argumento genérico enviado por el servicio real. */
    @Test
    void publicaUnExamenConPreguntasUsandoInyeccionPorConstructor() {
        var examen = new Examen(1, "Matemáticas");
        when(repositorio.buscar(1)).thenReturn(Optional.of(examen));
        preguntas.add("¿Cuánto es 2 + 2?");

        assertEquals(Optional.of(examen), servicio.publicar(1, preguntas));

        verify(repositorio).buscar(1);
        verify(preguntas).add("¿Cuánto es 2 + 2?");
        verify(bitacora).publicado(org.mockito.ArgumentMatchers.same(examen), preguntasCapturadas.capture());
        assertEquals(List.of("¿Cuánto es 2 + 2?"), preguntasCapturadas.getValue());
        assertTrue(mockingDetails(preguntas).isSpy());
    }

    /** Comprueba que una búsqueda vacía evita publicar y distingue el comportamiento del resultado. */
    @Test
    void omiteLaPublicacionCuandoElExamenNoExiste() {
        when(repositorio.buscar(2)).thenReturn(Optional.empty());

        assertTrue(servicio.publicar(2, List.of()).isEmpty());

        verify(repositorio).buscar(2);
        verifyNoInteractions(bitacora);
    }

    /** Combina un dato parametrizado por Jupiter y un mock nuevo resuelto por Mockito para cada invocación. */
    @ParameterizedTest
    @ValueSource(ints = {5, 8})
    void resuelveMocksDeCampoConstructorYMetodo(int id, @Mock RepositorioExamenes mockDeMetodo) {
        var examen = new Examen(id, "Ciencias");
        when(proveedorDeId.getAsInt()).thenReturn(id);
        when(mockDeMetodo.buscar(id)).thenReturn(Optional.of(examen));

        assertSame(examen, mockDeMetodo.buscar(proveedorDeId.getAsInt()).orElseThrow());
        assertTrue(mockingDetails(proveedorDeId).isMock());
        assertTrue(mockingDetails(repositorio).isMock());
        assertTrue(mockingDetails(repositorio).getMockCreationSettings().getMockName().toString()
                .contains("repositorioDeExamenes"));
        assertNotSame(repositorio, mockDeMetodo);
    }

    interface RepositorioExamenes {
        Optional<Examen> buscar(int id);
    }

    interface Bitacora {
        void publicado(Examen examen, List<String> preguntas);
    }

    record Examen(int id, String nombre) {
    }

    static final class ServicioExamenes {
        private final RepositorioExamenes repositorio;
        private final Bitacora bitacora;

        ServicioExamenes(RepositorioExamenes repositorio, Bitacora bitacora) {
            this.repositorio = repositorio;
            this.bitacora = bitacora;
        }

        Optional<Examen> publicar(int id, List<String> preguntas) {
            Optional<Examen> examen = repositorio.buscar(id);
            examen.ifPresent(valor -> bitacora.publicado(valor, List.copyOf(preguntas)));
            return examen;
        }
    }
}

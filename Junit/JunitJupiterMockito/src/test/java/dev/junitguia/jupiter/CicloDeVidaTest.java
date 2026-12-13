package dev.junitguia.jupiter;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.DisplayNameGenerator.IndicativeSentences.SentenceFragment;
import org.junit.jupiter.api.IndicativeSentencesGeneration;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestClassOrder;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Contrato reutilizable. Jupiter hereda pruebas y callbacks de métodos default. */
interface ContratoDeNombres {

    String nombre();

    /** Define un requisito común a todas las implementaciones del contrato. */
    @Test
    default void el_nombre_debe_existir() {
        assertTrue(!nombre().isBlank());
    }
}

/** Fixture heredado. JUnit llama al BeforeEach de la superclase antes del de la subclase. */
abstract class FixtureConBase {

    final List<String> eventos = new ArrayList<>();

    /** Prepara la fase base antes de cada método ejecutado por Jupiter. */
    @BeforeEach
    void prepararBase() {
        eventos.add("base");
    }
}

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
@TestClassOrder(ClassOrderer.OrderAnnotation.class)
class CicloDeVidaTest extends FixtureConBase implements ContratoDeNombres {

    static String sistema;
    private List<String> carrito;

    /** Inicializa un recurso de clase una vez para el ciclo PER_METHOD predeterminado. */
    @BeforeAll
    static void iniciarSistema() {
        sistema = "catálogo";
    }

    /** Crea un fixture fresco por método, después de la preparación heredada. */
    @BeforeEach
    void prepararCarrito() {
        carrito = new ArrayList<>();
        eventos.add("carrito");
    }

    /** Ejecuta la limpieza de cada instancia y comprueba que sí se preparó el fixture. */
    @AfterEach
    void limpiarCarrito() {
        assertNotNull(carrito);
        carrito.clear();
    }

    /** Libera el recurso compartido una vez se completan las pruebas de la clase. */
    @AfterAll
    static void cerrarSistema() {
        sistema = null;
    }

    @Override
    public String nombre() {
        return sistema;
    }

    /** Comprueba el orden de preparación y que la meta-anotación agrega una etiqueta. */
    @PruebaRapida
    void el_carrito_comienza_vacio(TestInfo testInfo) {
        assertEquals(List.of("base", "carrito"), eventos);
        assertTrue(carrito.isEmpty());
        assertTrue(testInfo.getTags().contains("rapida"));
    }

    /** Combina el motor Jupiter y una etiqueta para formar una anotación del equipo. */
    @Target({METHOD, ANNOTATION_TYPE})
    @Retention(RUNTIME)
    @Test
    @Tag("rapida")
    @interface PruebaRapida {
    }

    @Nested
    @Order(1)
    @DisplayName("Carrito con un artículo")
    class ConArticulo {

        /** Agrega un dato tras ejecutar el BeforeEach de la clase exterior. */
        @BeforeEach
        void agregarArticulo() {
            carrito.add("libro");
        }

        /** La clase interna no estática accede al fixture exterior y agrega sus propias condiciones. */
        @Test
        void conserva_el_contexto_exterior() {
            assertEquals(List.of("libro"), carrito);
            assertEquals(List.of("base", "carrito"), eventos);
        }
    }

    @Nested
    @Order(2)
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    class ConInstanciaCompartida {

        private final List<String> fases = new ArrayList<>();

        /** PER_CLASS permite BeforeAll de instancia y conserva campos entre los métodos. */
        @BeforeAll
        void prepararFlujo() {
            fases.add("creado");
        }

        /** El orden explícito modela un flujo deliberadamente compartido. */
        @Test
        @Order(1)
        void agregaElPrimerPaso() {
            assertEquals(List.of("creado"), fases);
            fases.add("procesado");
        }

        /** Comprueba el estado que dejó el paso anterior de esta clase. */
        @Test
        @Order(2)
        void leeElPasoAnterior() {
            assertEquals(List.of("creado", "procesado"), fases);
        }

        /** PER_CLASS permite limpiar el mismo estado en un AfterAll no estático. */
        @AfterAll
        void finalizarFlujo() {
            fases.clear();
        }
    }

    /** Clase Java estática utilizada como dato del ejercicio. */
    static class Calculador {
        static int total(int cantidad, int precio) {
            return cantidad * precio;
        }
    }

    /** Invoca un método estático de producción desde un método de prueba de instancia. */
    @Test
    void pruebaUnaClaseEstaticaPorSuResultado() {
        assertEquals(12, Calculador.total(3, 4));
    }
}

@IndicativeSentencesGeneration(separator = " → ")
@SentenceFragment("Nombre del catálogo")
class NombresDeReporteTest {

    /** El generador concatena los fragmentos de la clase y el método con el separador declarado. */
    @Test
    @SentenceFragment("se muestra en el reporte")
    void generaUnNombreCompuesto(TestInfo informacion) {
        assertEquals("Nombre del catálogo → se muestra en el reporte", informacion.getDisplayName());
    }
}

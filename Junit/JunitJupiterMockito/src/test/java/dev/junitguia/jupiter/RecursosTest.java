package dev.junitguia.jupiter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.TimeZone;

import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.api.parallel.ResourceAccessMode;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.util.ClearSystemProperty;
import org.junit.jupiter.api.util.DefaultLocale;
import org.junit.jupiter.api.util.DefaultTimeZone;
import org.junit.jupiter.api.util.ReadsDefaultLocale;
import org.junit.jupiter.api.util.ReadsDefaultTimeZone;
import org.junit.jupiter.api.util.ReadsSystemProperty;
import org.junit.jupiter.api.util.RestoreSystemProperties;
import org.junit.jupiter.api.util.SetSystemProperty;
import org.junit.jupiter.api.util.WritesDefaultLocale;
import org.junit.jupiter.api.util.WritesDefaultTimeZone;
import org.junit.jupiter.api.util.WritesSystemProperty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("jupiter")
@Execution(ExecutionMode.CONCURRENT)
class RecursosTest {

    private static final String REGION = "dev.junitguia.region";

    @TempDir
    Path temporalDelFixture;

    @AutoClose
    BufferedReader lector = new BufferedReader(new StringReader("inventario"));

    /** Cada parámetro TempDir tiene su propio directorio y ALWAYS solicita la limpieza al terminar. */
    @Test
    void escribeEnUnDirectorioTemporal(@TempDir(cleanup = CleanupMode.ALWAYS) Path temporal)
            throws IOException {
        Path archivo = Files.writeString(temporal.resolve("pedido.txt"), "pedido-42");
        assertEquals("pedido-42", Files.readString(archivo));
        assertNotEquals(temporalDelFixture, temporal);
    }

    /** AutoClose cierra el lector del campo al terminar el ciclo de la instancia. */
    @Test
    void consumeUnRecursoAutocerrable() throws IOException {
        assertEquals("inventario", lector.readLine());
        assertNull(lector.readLine());
    }

    /** TestInfo obtiene metadatos y TestReporter los entrega a los consumidores del reporte. */
    @Test
    void publicaDatosDeDiagnostico(TestInfo informacion, TestReporter reporte) {
        assertTrue(informacion.getTags().contains("jupiter"));
        String metodo = informacion.getTestMethod().orElseThrow().getName();
        assertEquals("publicaDatosDeDiagnostico", metodo);
        reporte.publishEntry("metodo", metodo);
    }

    /** Estas extensiones acotan la configuración global mientras ejecuta este ejemplo. */
    @Test
    @DefaultLocale("es-CO")
    @DefaultTimeZone("America/Bogota")
    @SetSystemProperty(key = REGION, value = "CO")
    @ClearSystemProperty(key = "dev.junitguia.temporal")
    void aplicaYProtegeLaConfiguracionGlobal() {
        assertEquals(Locale.forLanguageTag("es-CO"), Locale.getDefault());
        assertEquals("America/Bogota", TimeZone.getDefault().getID());
        assertEquals("CO", System.getProperty(REGION));
        assertNull(System.getProperty("dev.junitguia.temporal"));
    }

    /** Declara lecturas del estado global para coordinar el acceso con pruebas escritoras. */
    @Test
    @ReadsDefaultLocale
    @ReadsDefaultTimeZone
    @ReadsSystemProperty
    void declaraAccesoDeLectura() {
        assertNotNull(Locale.getDefault());
        assertNotNull(TimeZone.getDefault());
        String region = System.getProperty(REGION, "sin configurar");
        assertNotNull(region);
    }

    /** Declara escrituras globales. RestoreSystemProperties restituye la propiedad escrita a mano. */
    @Test
    @WritesDefaultLocale
    @WritesDefaultTimeZone
    @WritesSystemProperty
    @RestoreSystemProperties
    void restauraConfiguracionEscritaPorElCodigoDePrueba() {
        Locale idioma = Locale.getDefault();
        TimeZone zona = TimeZone.getDefault();
        try {
            Locale.setDefault(Locale.ROOT);
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            System.setProperty(REGION, "prueba");
            assertEquals(Locale.ROOT, Locale.getDefault());
            assertEquals("UTC", TimeZone.getDefault().getID());
            assertEquals("prueba", System.getProperty(REGION));
        } finally {
            Locale.setDefault(idioma);
            TimeZone.setDefault(zona);
        }
    }

    /** Declara un bloqueo compartido de solo lectura sobre un recurso propio de la suite. */
    @Test
    @ResourceLock(value = "demo.catalogo", mode = ResourceAccessMode.READ)
    void usaUnBloqueoDeLectura() {
        assertTrue("catálogo".startsWith("cat"));
    }

    /** Declara acceso exclusivo al mismo recurso dentro del plan de ejecución. */
    @Test
    @ResourceLock(value = "demo.catalogo", mode = ResourceAccessMode.READ_WRITE)
    void usaUnBloqueoDeEscritura() {
        assertEquals("CATÁLOGO", "catálogo".toUpperCase(Locale.ROOT));
    }
}

@Isolated("Demuestra exclusión frente a las demás clases Jupiter del plan")
class RecursoAisladoTest {

    /** Isolated reserva la ejecución de la clase frente a otros tests del motor Jupiter. */
    @Test
    void ejecutaUnCasoAislado() {
        assertTrue(Runtime.getRuntime().availableProcessors() > 0);
    }
}

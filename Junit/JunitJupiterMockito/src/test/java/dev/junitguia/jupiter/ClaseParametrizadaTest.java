package dev.junitguia.jupiter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.AfterParameterizedClassInvocation;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ParameterizedClass(name = "[{index}] {0}")
@MethodSource("archivos")
class ClaseParametrizadaTest {

    @Parameter
    Archivo archivo;

    static Stream<Archivo> archivos() {
        return Stream.of(new Archivo("inventario"), new Archivo("pedidos"));
    }

    /** Prepara el argumento compartido una vez por invocación de la clase completa. */
    @BeforeParameterizedClassInvocation
    static void creaArchivo(Archivo archivo, @TempDir Path directorio) throws IOException {
        archivo.ruta = Files.writeString(directorio.resolve(archivo.nombre + ".txt"), archivo.nombre);
    }

    /** Lee el argumento inyectado en el campo mediante Parameter. */
    @Test
    void usaElNombreDelArchivoDeLaInvocacion() {
        assertEquals(archivo.nombre + ".txt", archivo.ruta.getFileName().toString());
    }

    /** El segundo método vuelve a ejecutarse con cada argumento de la clase. */
    @Test
    void compruebaQueElArgumentoYaFuePreparado() {
        assertTrue(Files.isRegularFile(archivo.ruta));
    }

    /** Inspecciona el argumento tras finalizar todos los métodos de la invocación. */
    @AfterParameterizedClassInvocation
    static void verificaArchivo(Archivo archivo) throws IOException {
        assertEquals(archivo.nombre, Files.readString(archivo.ruta));
    }

    static class Archivo {
        final String nombre;
        Path ruta;

        Archivo(String nombre) {
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }
}

@ParameterizedClass
@ValueSource(strings = {"libro", "lápiz"})
class ConstructorParametrizadoTest {

    private final String articulo;

    ConstructorParametrizadoTest(String articulo) {
        this.articulo = articulo;
    }

    /** Jupiter puede inyectar el argumento en el constructor con el ciclo PER_METHOD. */
    @Test
    void usaInyeccionPorConstructor() {
        assertTrue(articulo.startsWith("l"));
    }
}

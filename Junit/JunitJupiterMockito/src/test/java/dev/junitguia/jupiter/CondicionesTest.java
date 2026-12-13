package dev.junitguia.jupiter;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledForJreRange;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.junit.jupiter.api.condition.DisabledOnJre;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.EnabledForJreRange;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.condition.EnabledInNativeImage;
import org.junit.jupiter.api.condition.EnabledOnJre;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.JRE;
import org.junit.jupiter.api.condition.OS;

import java.nio.file.FileSystems;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class CondicionesTest {

    /** Demuestra un caso siempre omitido con un motivo visible en el reporte. */
    @Disabled("Ejemplo deliberadamente deshabilitado")
    @Test
    void muestraUnaOmisionExplicita() {
        fail("Esta línea nunca se ejecuta en una operación normal");
    }

    /** Restringe el ejemplo a sistemas de escritorio compatibles con el ejercicio. */
    @Test
    @EnabledOnOs({OS.LINUX, OS.MAC, OS.WINDOWS})
    @DisabledOnOs(OS.AIX)
    void restringePorSistemaOperativo() {
        assertTrue(FileSystems.getDefault().getSeparator().length() == 1);
    }

    /** Permite las dos versiones de Java previstas para el proyecto. */
    @Test
    @EnabledOnJre({JRE.JAVA_21, JRE.JAVA_25})
    @DisabledOnJre(JRE.JAVA_26)
    void restringeAVersionesConcretasDeJava() {
        int java = Runtime.version().feature();
        assertTrue(java == 21 || java == 25);
    }

    /** Modela compatibilidad con un intervalo inclusivo y excluye versiones posteriores. */
    @Test
    @EnabledForJreRange(min = JRE.JAVA_21, max = JRE.JAVA_25)
    @DisabledForJreRange(min = JRE.JAVA_26)
    void restringePorRangoDeJava() {
        assertTrue(Runtime.version().feature() >= 21 && Runtime.version().feature() <= 25);
    }

    /** Las condiciones usan una expresión regular para comparar una variable del proceso. */
    @Test
    @EnabledIfEnvironmentVariable(named = "PATH", matches = ".+")
    @DisabledIfEnvironmentVariable(named = "JUNIT_GUIA_OMITIR_ENTORNO", matches = "true")
    void restringePorVariableDeEntorno() {
        assertFalse(System.getenv("PATH").isBlank());
    }

    /** Las propiedades de la JVM se pueden fijar con -D en Maven o en la configuración del IDE. */
    @Test
    @EnabledIfSystemProperty(named = "java.specification.version", matches = "21|25")
    @DisabledIfSystemProperty(named = "junit.guia.omitir.propiedad", matches = "true")
    void restringePorPropiedadDeSistema() {
        assertNotNull(System.getProperty("java.specification.version"));
    }

    /** Una condición propia consulta métodos booleanos en lugar de expresiones regulares. */
    @Test
    @EnabledIf("javaCompatible")
    @DisabledIf("faltanRequisitos")
    void restringePorPredicadoPropio() {
        assertTrue(javaCompatible());
    }

    static boolean javaCompatible() {
        return Runtime.version().feature() >= 21;
    }

    static boolean faltanRequisitos() {
        return Runtime.version().feature() < 21;
    }

    /** Solo se ejecuta si las pruebas se compilan y ejecutan como un ejecutable nativo de GraalVM. */
    @Test
    @EnabledInNativeImage
    void seActivaEnUnaImagenNativa() {
        assertEqualsModoNativo();
    }

    /** Comprueba el comportamiento cuando el proceso ejecutor es una JVM convencional. */
    @Test
    @DisabledInNativeImage
    void seActivaEnLaJvm() {
        assertNotNull(System.getProperty("java.vm.name"));
    }

    private static void assertEqualsModoNativo() {
        assertTrue("runtime".equals(System.getProperty("org.graalvm.nativeimage.imagecode")));
    }
}

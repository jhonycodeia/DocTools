package dev.mascotas.karate.runners;

import io.karatelabs.core.Runner;
import io.karatelabs.core.SuiteResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Ejercicio de ejecución secuencial con filtro por nombre. */
class KarateSecuencialTest {

    /** Ejecuta un ejercicio de datos sin iniciar Spring Boot. */
    @Test
    void seleccionaUnEscenarioPorNombre() {
        SuiteResult resultado = Runner.path("classpath:ejercicios/dsl")
                .tags("@interop")
                .outputDir("target/karate-reports/secuencial")
                .parallel(1);

        assertEquals(1, resultado.getScenarioCount());
        assertFalse(resultado.isFailed(), () -> String.join(System.lineSeparator(), resultado.getErrors()));
    }
}

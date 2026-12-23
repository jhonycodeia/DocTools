package dev.mascotas.karate.runners;

import io.karatelabs.core.Runner;
import io.karatelabs.core.SuiteResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Ejercicio optativo de CDP que inicia un navegador Chromium en modo headless. */
class KarateNavegadorEjercicio {

    /** Ejecuta la página del mock si se selecciona explícitamente esta clase en Maven. */
    @Test
    void completaFichaEnElNavegador() {
        SuiteResult resultado = Runner.path("classpath:ejercicios/navegador/ficha.feature")
                .tags("@ui")
                .outputDir("target/karate-reports/navegador")
                .parallel(1);

        assertEquals(1, resultado.getScenarioCount());
        assertFalse(resultado.isFailed(), () -> String.join(System.lineSeparator(), resultado.getErrors()));
    }
}

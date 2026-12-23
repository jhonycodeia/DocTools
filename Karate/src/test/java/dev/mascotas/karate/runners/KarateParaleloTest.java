package dev.mascotas.karate.runners;

import dev.mascotas.karate.soporte.MascotasEnPruebas;
import io.karatelabs.core.RunEventType;
import io.karatelabs.core.Runner;
import io.karatelabs.core.SuiteResult;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ejercicio de suite paralela, propiedades por ejecución y reportes para CI. */
class KarateParaleloTest extends MascotasEnPruebas {

    /** Ejecuta el catálogo completo y comprueba que Karate produjo un resultado real. */
    @Test
    void ejecutaLaSuite() {
        AtomicInteger cierresDeSuite = new AtomicInteger();
        SuiteResult resultado = Runner.path("classpath:ejercicios")
                .tags("~@manual")
                .karateEnv("local")
                .systemProperty("lab.baseUrl", baseUrl())
                .systemProperty("lab.cliente", "suite-paralela")
                .listener(evento -> {
                    if (evento.getType() == RunEventType.SUITE_EXIT) {
                        cierresDeSuite.incrementAndGet();
                    }
                    return true;
                })
                .outputDir("target/karate-reports/paralelo")
                .outputHtmlReport(true)
                .outputJunitXml(true)
                .outputCucumberJson(true)
                .outputJsonLines(true)
                .parallel(4);

        assertTrue(resultado.getScenarioCount() > 0, "La selección debe contener escenarios");
        assertFalse(resultado.isFailed(), () -> String.join(System.lineSeparator(), resultado.getErrors()));
        assertEquals(1, cierresDeSuite.get());
    }
}

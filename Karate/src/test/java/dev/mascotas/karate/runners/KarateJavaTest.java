package dev.mascotas.karate.runners;

import io.karatelabs.core.FeatureResult;
import io.karatelabs.core.Runner;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Ejercicio de invocación de un feature directamente desde Java. */
class KarateJavaTest {

    /** Entrega parámetros y lee variables de salida de un feature. */
    @Test
    void invocaFeatureConArgumentos() {
        FeatureResult resultado = Runner.runFeature("classpath:soporte/desde-java.feature",
                Map.of("nombre", "Nube"));

        assertFalse(resultado.isFailed(), resultado::getFailureMessage);
        assertEquals(1, resultado.getScenarioCount());
        assertEquals("mascota-Nube", resultado.getResultVariables().get("etiqueta"));
    }
}

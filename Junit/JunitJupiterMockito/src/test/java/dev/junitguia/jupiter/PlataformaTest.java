package dev.junitguia.jupiter;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.platform.launcher.EngineFilter;
import org.junit.platform.launcher.TagFilter;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.testkit.engine.EngineTestKit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

class PlataformaTest {

    /** Launcher descubre primero, filtra por etiquetas y luego ejecuta el plan con un listener. */
    @Test
    void descubreYEjecutaUnSubconjuntoConLauncher() {
        var solicitud = LauncherDiscoveryRequestBuilder.request()
                .selectors(selectClass(FixtureDeResultados.class))
                .filters(EngineFilter.includeEngines("junit-jupiter"), TagFilter.includeTags("exito"))
                .build();
        var resultados = new SummaryGeneratingListener();

        try (var sesion = LauncherFactory.openSession()) {
            var launcher = sesion.getLauncher();
            var plan = launcher.discover(solicitud);
            assertEquals(1L, plan.countTestIdentifiers(identificador -> identificador.isTest()));
            launcher.execute(plan, resultados);
        }

        assertEquals(1L, resultados.getSummary().getTestsSucceededCount());
        assertEquals(0L, resultados.getSummary().getTotalFailureCount());
    }

    /** EngineTestKit comprueba eventos de éxito, fallo, aborto y omisión en un fixture controlado. */
    @Test
    void verificaEventosDelMotorConEngineTestKit() {
        EngineTestKit.engine("junit-jupiter")
                .selectors(selectClass(FixtureDeResultados.class))
                .execute()
                .testEvents()
                .assertStatistics(eventos -> eventos.started(3).succeeded(1).failed(1).aborted(1).skipped(1));
    }
}

/** Fixture con resultados intencionales. Surefire ejecuta PlataformaTest, que observa este fixture. */
class FixtureDeResultados {

    /** Produce un evento de éxito que puede seleccionarse por etiqueta. */
    @Test
    @Tag("exito")
    void resultadoCorrecto() {
        assertEquals(4, 2 * 2);
    }

    /** Produce un evento de fallo con diagnóstico controlado. */
    @Test
    void resultadoFallido() {
        fail("Fallo intencional observado por EngineTestKit");
    }

    /** Produce un aborto por suposición incumplida después de iniciar el método. */
    @Test
    void resultadoAbortado() {
        assumeTrue(false, "Entorno ausente a propósito");
    }

    /** Produce un evento omitido antes de iniciar el método. */
    @Disabled("Caso deliberadamente omitido en el fixture")
    @Test
    void resultadoOmitido() {
        fail("El fixture debe omitir esta invocación");
    }
}

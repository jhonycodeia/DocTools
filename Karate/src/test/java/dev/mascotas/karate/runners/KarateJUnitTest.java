package dev.mascotas.karate.runners;

import dev.mascotas.karate.soporte.MascotasEnPruebas;
import io.karatelabs.junit6.Karate;

/** Ejercicio de generación de pruebas dinámicas en el árbol de JUnit. */
class KarateJUnitTest extends MascotasEnPruebas {

    /**
     * Selecciona un escenario smoke mediante etiqueta y nombre.
     *
     * @return generación de nodos dinámicos de JUnit
     */
    @Karate.Test
    Karate smoke() {
        return Karate.run("classpath:ejercicios/crud/consultar.feature")
                .tags("@smoke")
                .scenarioName(".*catálogo.*")
                .karateEnv("local")
                .systemProperty("lab.baseUrl", baseUrl())
                .systemProperty("lab.cliente", "junit")
                .hierarchical(true)
                .outputDir("target/karate-reports/junit");
    }
}

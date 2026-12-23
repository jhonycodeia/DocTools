package dev.mascotas.karate.soporte;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Arranca la misma aplicación que usa el laboratorio en un puerto asignado por el SO. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class MascotasEnPruebas {

    @LocalServerPort
    private int puerto;

    /**
     * Expone la URL que se pasa a Karate como propiedad del runner.
     *
     * @return dirección HTTP del servidor de prueba
     */
    protected String baseUrl() {
        return "http://127.0.0.1:" + puerto;
    }
}

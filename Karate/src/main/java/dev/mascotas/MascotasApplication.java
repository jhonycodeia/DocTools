package dev.mascotas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Punto de entrada del laboratorio de Mascotas. */
@SpringBootApplication
public class MascotasApplication {

    /**
     * Arranca el servidor HTTP y registra los componentes Spring.
     *
     * @param args opciones de Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(MascotasApplication.class, args);
    }
}

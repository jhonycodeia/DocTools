package dev.junitguia.spring;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.client.RestTestClient;

@Tag("integracion")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class CatalogoHttpIT {
    @Autowired RestTestClient cliente;
    @Autowired LibroRepositorio libros;

    /** Arranca el servidor en un puerto libre y recorre HTTP, controlador, servicio y H2. */
    @Test
    void sirveElLibroGuardadoAPartirDeSuIsbn() {
        Libro guardado = libros.save(new Libro("http-123", "Integración HTTP"));
        try {
            cliente.get().uri("/libros/{isbn}", "http-123").exchange()
                    .expectStatus().isOk()
                    .expectBody(LibroDto.class).isEqualTo(new LibroDto("http-123", "Integración HTTP"));
        } finally {
            libros.delete(guardado);
        }
    }

    /** Comprueba un 404 mediante una petición HTTP real al servidor embebido. */
    @Test
    void devuelve404ParaUnIsbnAusente() {
        cliente.get().uri("/libros/{isbn}", "http-ausente").exchange().expectStatus().isNotFound();
    }
}

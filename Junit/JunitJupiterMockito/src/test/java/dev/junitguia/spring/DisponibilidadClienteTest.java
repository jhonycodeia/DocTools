package dev.junitguia.spring;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@Tag("spring")
@RestClientTest(value = DisponibilidadCliente.class, properties = "catalogo.disponibilidad.url=https://proveedor.invalid")
class DisponibilidadClienteTest {
    @Autowired DisponibilidadCliente cliente;
    @Autowired MockRestServiceServer servidor;

    @AfterEach
    void limpiarExpectativasDelServidor() {
        servidor.reset();
    }

    /** Intercepta la petición saliente, comprueba la ruta y deserializa una respuesta simulada. */
    @Test
    void convierteElJsonDelProveedorEnUnRecord() {
        servidor.expect(requestTo("https://proveedor.invalid/existencias/123"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"unidades\":4}", MediaType.APPLICATION_JSON));

        assertEquals(4, cliente.buscar("123").unidades());
        servidor.verify();
    }

    /** Comprueba que un 404 del proveedor se traduce en la excepción tipada de RestClient. */
    @Test
    void reportaUnRecursoInexistente() {
        servidor.expect(requestTo("https://proveedor.invalid/existencias/999")).andRespond(withResourceNotFound());

        assertThrows(HttpClientErrorException.NotFound.class, () -> cliente.buscar("999"));
        servidor.verify();
    }
}

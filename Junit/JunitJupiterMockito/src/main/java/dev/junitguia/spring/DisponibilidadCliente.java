package dev.junitguia.spring;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class DisponibilidadCliente {
    private final RestClient cliente;

    public DisponibilidadCliente(RestClient.Builder builder,
                                 @Value("${catalogo.disponibilidad.url:https://inventario.invalid}") String url) {
        this.cliente = builder.baseUrl(url).build();
    }

    public Disponibilidad buscar(String isbn) {
        return cliente.get().uri("/existencias/{isbn}", isbn).retrieve().body(Disponibilidad.class);
    }

    public record Disponibilidad(int unidades) {
    }
}

package com.doctools.springreactive.orquestacion;

import java.net.URI;
import java.time.Duration;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientException;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

@Component
public class ClienteDependencias {
    private final WebClient webClient;
    private final Environment entorno;
    private final String baseUrl;

    public ClienteDependencias(WebClient.Builder builder, Environment entorno,
                              @Value("${lab.servicios.base-url}") String baseUrl) {
        this.webClient = builder.build();
        this.entorno = entorno;
        this.baseUrl = baseUrl;
    }

    public Mono<DependenciasController.Dato> consultar(String servicio, boolean falla) {
        return Mono.defer(() -> webClient.get().uri(uri(servicio, falla)).retrieve()
                        .bodyToMono(DependenciasController.Dato.class))
                .timeout(Duration.ofSeconds(3))
                .switchIfEmpty(Mono.error(new FallaDependencia(servicio, null)))
                .onErrorMap(WebClientException.class, error -> new FallaDependencia(servicio, error))
                .onErrorMap(TimeoutException.class, error -> new FallaDependencia(servicio, error));
    }

    private URI uri(String servicio, boolean falla) {
        // local.server.port también contiene el puerto real cuando la prueba usa RANDOM_PORT.
        String destino = baseUrl.isBlank() ? "http://127.0.0.1:"
                + entorno.getRequiredProperty("local.server.port") : baseUrl;
        return UriComponentsBuilder.fromUriString(destino)
                .pathSegment("api", "dependencias", servicio)
                .queryParam("falla", falla).build().toUri();
    }

    public static final class FallaDependencia extends RuntimeException {
        private final String servicio;

        public FallaDependencia(String servicio, Throwable causa) {
            super("Falló la dependencia " + servicio, causa);
            this.servicio = servicio;
        }

        public String servicio() {
            return servicio;
        }
    }
}

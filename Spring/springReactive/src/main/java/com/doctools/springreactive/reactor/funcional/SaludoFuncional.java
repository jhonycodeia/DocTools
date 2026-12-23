package com.doctools.springreactive.reactor.funcional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/** Una ruta funcional y el adaptador de una API síncrona simulada. */
@Configuration(proxyBeanMethods = false)
public class SaludoFuncional {
    @Bean
    RouterFunction<ServerResponse> saludo() {
        return RouterFunctions.route()
                .GET("/api/funcional/saludo", peticion ->
                        saludoAsincrono(peticion.queryParam("nombre").orElse("Reactor"))
                                .flatMap(saludo -> ServerResponse.ok().bodyValue(saludo)))
                .build();
    }

    public Mono<Saludo> saludoAsincrono(String nombre) {
        return Mono.fromCallable(() -> saludoLegado(nombre)).subscribeOn(Schedulers.boundedElastic());
    }

    private Saludo saludoLegado(String nombre) throws InterruptedException {
        Thread.sleep(20); // Simula una dependencia bloqueante que solo se ejecuta en boundedElastic.
        return new Saludo("Hola, " + nombre);
    }

    public record Saludo(String mensaje) {
    }
}

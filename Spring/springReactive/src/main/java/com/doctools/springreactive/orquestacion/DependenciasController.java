package com.doctools.springreactive.orquestacion;

import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

/** Dos dependencias HTTP de laboratorio que permiten provocar fallos reproducibles. */
@RestController
@RequestMapping("/api/dependencias")
public class DependenciasController {
    @GetMapping("/inventario")
    public Mono<Dato> inventario(@RequestParam(defaultValue = "false") boolean falla) {
        return responder("inventario", 12, 80, falla);
    }

    @GetMapping("/precio")
    public Mono<Dato> precio(@RequestParam(defaultValue = "false") boolean falla) {
        return responder("precio", 42, 180, falla);
    }

    private Mono<Dato> responder(String servicio, int valor, long demora, boolean falla) {
        return Mono.delay(Duration.ofMillis(demora))
                .flatMap(tick -> falla
                        ? Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, servicio))
                        : Mono.just(new Dato(servicio, valor)));
    }

    public record Dato(String servicio, int valor) {
    }
}

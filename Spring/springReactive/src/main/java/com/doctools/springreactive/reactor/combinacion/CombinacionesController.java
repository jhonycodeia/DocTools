package com.doctools.springreactive.reactor.combinacion;

import java.time.Duration;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Compara el emparejamiento de valores con el intercalado de fuentes. */
@RestController
@RequestMapping("/api/combinaciones")
public class CombinacionesController {
    @GetMapping("/zip")
    public Mono<Par> zip(@RequestParam(defaultValue = "false") boolean vacio) {
        Mono<String> nombre = vacio ? Mono.empty() : Mono.just("cuaderno");
        return Mono.zip(nombre, Mono.just(42), Par::new);
    }

    @GetMapping("/zip-flux")
    public Flux<Par> zipFlux() {
        return Flux.zip(Flux.just("a", "b", "c"), Flux.just(1, 2), Par::new);
    }

    @GetMapping("/{operador}")
    public Mono<List<String>> combinarHttp(@PathVariable String operador) {
        return combinar(operador).collectList();
    }

    public Flux<String> combinar(String operador) {
        Flux<String> lenta = Mono.delay(Duration.ofMillis(200)).thenReturn("lenta").flux();
        Flux<String> rapida = Mono.delay(Duration.ofMillis(50)).thenReturn("rápida").flux();
        return switch (operador) {
            case "merge" -> Flux.merge(lenta, rapida);
            case "concat" -> Flux.concat(lenta, rapida);
            case "race" -> Flux.firstWithSignal(lenta, rapida);
            default -> Flux.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Operador desconocido"));
        };
    }

    public record Par(String nombre, int numero) {
    }
}

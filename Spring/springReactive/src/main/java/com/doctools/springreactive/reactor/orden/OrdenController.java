package com.doctools.springreactive.reactor.orden;

import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Ejecuta las mismas tareas con distintas garantías de concurrencia y orden. */
@RestController
@RequestMapping("/api/orden")
public class OrdenController {
    @GetMapping("/{operador}")
    public Flux<Integer> ejecutar(@PathVariable String operador) {
        Flux<Integer> ids = Flux.range(1, 3);
        return switch (operador) {
            case "flat-map" -> ids.flatMap(this::tarea, 3);
            case "flat-map-sequential" -> ids.flatMapSequential(this::tarea, 3);
            case "concat-map" -> ids.concatMap(this::tarea);
            default -> Flux.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Operador desconocido"));
        };
    }

    private Mono<Integer> tarea(int id) {
        // Los primeros IDs tardan más para hacer visible el orden de llegada.
        return Mono.delay(Duration.ofMillis((4 - id) * 100L)).thenReturn(id);
    }
}

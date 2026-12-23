package com.doctools.springreactive.reactor.fuentes;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Ejercicio de creación, suscripción y señales terminales. */
@RestController
@RequestMapping("/api/fuentes")
public class FuentesController {
    @GetMapping("/mono/{fuente}")
    public Mono<String> mono(@PathVariable String fuente) {
        return switch (fuente) {
            case "just" -> Mono.just("valor inmediato");
            case "just-or-empty" -> Mono.justOrEmpty(Optional.of("valor opcional"));
            case "empty" -> Mono.empty();
            case "error" -> Mono.error(new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "Error de demostración"));
            case "defer" -> Mono.defer(() -> Mono.just("evaluado al suscribirse"));
            case "supplier" -> Mono.fromSupplier(() -> "producido por el supplier");
            case "never" -> Mono.<String>never()
                    .timeout(Duration.ofMillis(150), Mono.just("sin señal dentro del plazo"));
            default -> Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Fuente desconocida"));
        };
    }

    @GetMapping("/flux/{fuente}")
    public Flux<Integer> flux(@PathVariable String fuente) {
        return switch (fuente) {
            case "just" -> Flux.just(10, 20, 30);
            case "iterable" -> Flux.fromIterable(List.of(1, 2, 3));
            case "range" -> Flux.range(1, 4);
            case "generate" -> Flux.generate(() -> 1, (valor, sink) -> {
                sink.next(valor);
                if (valor == 3) {
                    sink.complete();
                }
                return valor + 1;
            });
            default -> Flux.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Fuente desconocida"));
        };
    }

    @GetMapping("/suscripciones")
    public Mono<Instantaneas> suscripciones() {
        return Mono.defer(() -> {
            AtomicInteger contador = new AtomicInteger();
            Mono<Integer> eager = Mono.just(contador.incrementAndGet());
            Mono<Integer> diferido = Mono.fromSupplier(contador::incrementAndGet);
            Mono<Integer> cacheado = Mono.fromSupplier(contador::incrementAndGet).cache();
            // Se reutilizan las mismas instancias para observar qué ocurre al volver a suscribirse.
            return Flux.concat(eager, eager, diferido, diferido, cacheado, cacheado)
                    .collectList()
                    .map(valores -> new Instantaneas(valores.subList(0, 2),
                            valores.subList(2, 4), valores.subList(4, 6)));
        });
    }

    public record Instantaneas(List<Integer> just, List<Integer> diferido, List<Integer> cache) {
    }
}

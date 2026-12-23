package com.doctools.springreactive.reactor.resiliencia;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

/** Recuperaciones locales y reintentos limitados a fallos transitorios. */
@RestController
@RequestMapping("/api/resiliencia")
public class ResilienciaController {
    @GetMapping("/fallback")
    public Mono<String> fallback(@RequestParam(defaultValue = "ok") String caso) {
        return switch (caso) {
            case "ok" -> Mono.just("principal");
            case "vacio" -> Mono.<String>empty()
                    .switchIfEmpty(Mono.fromSupplier(() -> "alternativa por vacío"));
            case "error" -> Mono.<String>error(new FallaTransitoria())
                    .onErrorReturn(FallaTransitoria.class, "alternativa por error");
            case "timeout" -> Mono.<String>never()
                    .timeout(Duration.ofMillis(100), Mono.just("alternativa por tiempo"));
            default -> Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Caso desconocido"));
        };
    }

    @GetMapping("/retry")
    public Mono<Intento> retry(@RequestParam(defaultValue = "2") int fallos) {
        if (fallos < 0 || fallos > 3) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "fallos debe estar entre 0 y 3"));
        }
        return Mono.defer(() -> {
            AtomicInteger intentos = new AtomicInteger();
            return Mono.fromSupplier(() -> {
                        int intento = intentos.incrementAndGet();
                        if (intento <= fallos) {
                            throw new FallaTransitoria();
                        }
                        return new Intento(intento, "ok");
                    })
                    .retryWhen(Retry.fixedDelay(2, Duration.ofMillis(75))
                            .filter(FallaTransitoria.class::isInstance)
                            .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
                    .onErrorMap(FallaTransitoria.class, error ->
                            new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Reintentos agotados", error));
        });
    }

    private static final class FallaTransitoria extends RuntimeException {
    }

    public record Intento(int numero, String resultado) {
    }
}

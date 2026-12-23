package com.doctools.springreactive.observabilidad;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/** Cuenta el resultado y mide la duración de cada suscripción. */
@RestController
@RequestMapping("/api/observabilidad")
public class ObservabilidadController {
    private final MeterRegistry registro;
    private final Timer duracion;

    public ObservabilidadController(MeterRegistry registro) {
        this.registro = registro;
        this.duracion = registro.timer("lab.operacion.duracion");
    }

    @GetMapping("/operacion")
    public Mono<Medicion> operacion(@RequestParam(defaultValue = "false") boolean fallback) {
        return Mono.defer(() -> {
            Timer.Sample inicio = Timer.start(registro);
            Mono<String> trabajo = Mono.delay(Duration.ofMillis(30))
                    .flatMap(tick -> fallback ? Mono.error(new FallaSimulada()) : Mono.just("ok"));
            return trabajo.onErrorResume(FallaSimulada.class, error -> Mono.just("fallback"))
                    .map(resultado -> {
                        registro.counter("lab.operacion.resultados", "resultado", resultado).increment();
                        return new Medicion(resultado);
                    })
                    .doFinally(senal -> inicio.stop(duracion));
        });
    }

    private static final class FallaSimulada extends RuntimeException {
    }

    public record Medicion(String resultado) {
    }
}

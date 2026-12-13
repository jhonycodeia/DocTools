package com.doctools.graphql.pedidos.aplicacion;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/** Señal opcional. H2 conserva los eventos cuando el broker o un suscriptor está ausente. */
@Component
public class EventWakeups {

    private final Sinks.Many<Long> signals = Sinks.many().multicast().directBestEffort();

    public Flux<Long> signals() {
        return signals.asFlux();
    }

    public void signal(long sequence) {
        // La consulta periódica recupera señales descartadas y nunca avanza por este valor.
        signals.tryEmitNext(sequence);
    }
}

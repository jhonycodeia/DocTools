package com.doctools.springreactive.reactor.flujos;

import java.time.Duration;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** SSE, demanda por lotes y contexto de Reactor por suscripción. */
@RestController
@RequestMapping("/api/flujos")
public class FlujosController {
    @GetMapping(value = "/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Long>> sse() {
        return Flux.interval(Duration.ofMillis(100))
                .take(5)
                // El cliente puede demorar entre solicitudes de elementos. La fuente produce cinco como máximo.
                .onBackpressureBuffer(5)
                .map(numero -> ServerSentEvent.builder(numero)
                        .event("dato").id(Long.toString(numero)).build());
    }

    @GetMapping("/lotes")
    public Flux<List<Integer>> lotes() {
        return Flux.range(1, 10)
                .filter(numero -> numero % 2 == 0)
                .map(numero -> numero * 10)
                .limitRate(4)
                .buffer(2);
    }

    @GetMapping("/contexto")
    public Mono<Contexto> contexto(@RequestHeader(name = "X-Lab-Id", defaultValue = "local") String id) {
        return Mono.deferContextual(contexto -> Mono.just(new Contexto(contexto.get("labId"))))
                .contextWrite(contexto -> contexto.put("labId", id));
    }

    public record Contexto(String id) {
    }
}

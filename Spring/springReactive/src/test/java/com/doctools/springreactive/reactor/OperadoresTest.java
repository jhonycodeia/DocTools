package com.doctools.springreactive.reactor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.doctools.springreactive.reactor.combinacion.CombinacionesController;
import com.doctools.springreactive.reactor.flujos.FlujosController;
import com.doctools.springreactive.reactor.fuentes.FuentesController;
import com.doctools.springreactive.reactor.funcional.SaludoFuncional;
import com.doctools.springreactive.reactor.orden.OrdenController;
import com.doctools.springreactive.reactor.resiliencia.ResilienciaController;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.server.ResponseStatusException;
import reactor.test.StepVerifier;

class OperadoresTest {
    private final FuentesController fuentes = new FuentesController();
    private final OrdenController orden = new OrdenController();
    private final CombinacionesController combinaciones = new CombinacionesController();
    private final ResilienciaController resiliencia = new ResilienciaController();
    private final FlujosController flujos = new FlujosController();

    @ParameterizedTest
    @CsvSource({
            "just, valor inmediato", "just-or-empty, valor opcional",
            "defer, evaluado al suscribirse", "supplier, producido por el supplier"
    })
    void monoEmiteUnValor(String fuente, String valor) {
        StepVerifier.create(fuentes.mono(fuente)).expectNext(valor).verifyComplete();
    }

    @Test
    void monoVacioErrorYNever() {
        StepVerifier.create(fuentes.mono("empty")).verifyComplete();
        StepVerifier.create(fuentes.mono("error"))
                .expectErrorSatisfies(error -> verificarEstado(HttpStatus.UNPROCESSABLE_CONTENT, error)).verify();
        StepVerifier.withVirtualTime(() -> fuentes.mono("never"))
                .expectSubscription().expectNoEvent(Duration.ofMillis(149))
                .thenAwait(Duration.ofMillis(1)).expectNext("sin señal dentro del plazo").verifyComplete();
    }

    @Test
    void fluxUsaDistintasFuentes() {
        StepVerifier.create(fuentes.flux("just")).expectNext(10, 20, 30).verifyComplete();
        StepVerifier.create(fuentes.flux("iterable")).expectNext(1, 2, 3).verifyComplete();
        StepVerifier.create(fuentes.flux("range")).expectNext(1, 2, 3, 4).verifyComplete();
        StepVerifier.create(fuentes.flux("generate")).expectNext(1, 2, 3).verifyComplete();
    }

    @Test
    void reevaluacionYCacheConMultiplesSuscripciones() {
        StepVerifier.create(fuentes.suscripciones())
                .assertNext(datos -> {
                    assertEquals(List.of(1, 1), datos.just());
                    assertEquals(List.of(2, 3), datos.diferido());
                    assertEquals(List.of(4, 4), datos.cache());
                })
                .verifyComplete();
    }

    @Test
    void flatMapEmitePorLlegada() {
        StepVerifier.withVirtualTime(() -> orden.ejecutar("flat-map"))
                .thenAwait(Duration.ofMillis(300)).expectNext(3, 2, 1).verifyComplete();
    }

    @Test
    void flatMapSequentialLanzaTodoPeroEmiteEnOrden() {
        StepVerifier.withVirtualTime(() -> orden.ejecutar("flat-map-sequential"))
                .expectSubscription().expectNoEvent(Duration.ofMillis(299))
                .thenAwait(Duration.ofMillis(1)).expectNext(1, 2, 3).verifyComplete();
    }

    @Test
    void concatMapSuscribeUnaTareaALaVez() {
        StepVerifier.withVirtualTime(() -> orden.ejecutar("concat-map"))
                .thenAwait(Duration.ofMillis(300)).expectNext(1)
                .expectNoEvent(Duration.ofMillis(199))
                .thenAwait(Duration.ofMillis(101)).expectNext(2, 3).verifyComplete();
    }

    @Test
    void zipCombinaPorPosicionHastaLaFuenteMasCorta() {
        StepVerifier.create(combinaciones.zip(false)).expectNext(new CombinacionesController.Par("cuaderno", 42))
                .verifyComplete();
        StepVerifier.create(combinaciones.zip(true)).verifyComplete();
        StepVerifier.create(combinaciones.zipFlux())
                .expectNext(new CombinacionesController.Par("a", 1), new CombinacionesController.Par("b", 2))
                .verifyComplete();
    }

    @Test
    void mergeConcatYPrimeraSenal() {
        StepVerifier.withVirtualTime(() -> combinaciones.combinar("merge"))
                .thenAwait(Duration.ofMillis(200)).expectNext("rápida", "lenta").verifyComplete();
        StepVerifier.withVirtualTime(() -> combinaciones.combinar("concat"))
                .thenAwait(Duration.ofMillis(250)).expectNext("lenta", "rápida").verifyComplete();
        StepVerifier.withVirtualTime(() -> combinaciones.combinar("race"))
                .thenAwait(Duration.ofMillis(50)).expectNext("rápida").verifyComplete();
    }

    @ParameterizedTest
    @CsvSource({"ok, principal", "vacio, alternativa por vacío", "error, alternativa por error",
            "timeout, alternativa por tiempo"})
    void recuperaSegunLaSenal(String caso, String resultado) {
        StepVerifier.withVirtualTime(() -> resiliencia.fallback(caso))
                .thenAwait(Duration.ofMillis(100)).expectNext(resultado).verifyComplete();
    }

    @Test
    void retryTieneLimite() {
        StepVerifier.withVirtualTime(() -> resiliencia.retry(2))
                .thenAwait(Duration.ofMillis(150)).expectNext(new ResilienciaController.Intento(3, "ok"))
                .verifyComplete();
        StepVerifier.withVirtualTime(() -> resiliencia.retry(3))
                .thenAwait(Duration.ofMillis(150))
                .expectErrorSatisfies(error -> verificarEstado(HttpStatus.SERVICE_UNAVAILABLE, error)).verify();
        StepVerifier.create(resiliencia.retry(4))
                .expectErrorSatisfies(error -> verificarEstado(HttpStatus.BAD_REQUEST, error)).verify();
    }

    @Test
    void lotesConDemandaControladaYContexto() {
        StepVerifier.create(flujos.lotes(), 0)
                .thenRequest(1).expectNext(List.of(20, 40))
                .thenRequest(2).expectNext(List.of(60, 80), List.of(100))
                .verifyComplete();
        StepVerifier.create(flujos.contexto("peticion-21"))
                .expectNext(new FlujosController.Contexto("peticion-21")).verifyComplete();
    }

    @Test
    void sseEmiteCincoEventosYPuedeCancelarse() {
        StepVerifier.withVirtualTime(() -> flujos.sse().map(ServerSentEvent::data))
                .thenAwait(Duration.ofMillis(500)).expectNext(0L, 1L, 2L, 3L, 4L).verifyComplete();
        StepVerifier.withVirtualTime(flujos::sse)
                .thenAwait(Duration.ofMillis(100))
                .assertNext(evento -> assertEquals("0", evento.id())).thenCancel().verify();
    }

    @Test
    void sseConservaLosEventosMientrasElClienteDemoraLaDemanda() {
        StepVerifier.withVirtualTime(() -> flujos.sse().map(ServerSentEvent::data), 0)
                .expectSubscription().thenAwait(Duration.ofSeconds(1))
                .thenRequest(1).expectNext(0L)
                .thenRequest(4).expectNext(1L, 2L, 3L, 4L).verifyComplete();
    }

    @Test
    void funcionalAdaptaOperacionSincrona() {
        StepVerifier.create(new SaludoFuncional().saludoAsincrono("Java"))
                .expectNext(new SaludoFuncional.Saludo("Hola, Java")).verifyComplete();
    }

    private void verificarEstado(HttpStatus esperado, Throwable error) {
        assertEquals(esperado, ((ResponseStatusException) error).getStatusCode());
    }
}

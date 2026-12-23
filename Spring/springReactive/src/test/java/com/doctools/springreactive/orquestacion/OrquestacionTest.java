package com.doctools.springreactive.orquestacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.doctools.springreactive.orquestacion.OrquestacionService.Modo;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import reactor.test.publisher.PublisherProbe;
import reactor.test.publisher.TestPublisher;

@ExtendWith(MockitoExtension.class)
class OrquestacionTest {
    @Mock
    private ClienteDependencias cliente;
    private final SimpleMeterRegistry registro = new SimpleMeterRegistry();

    @ParameterizedTest
    @EnumSource(Modo.class)
    void ambasOperacionesSeSuscribenYElExitoNoRecupera(Modo modo) {
        var inventario = TestPublisher.<DependenciasController.Dato>create();
        var precio = TestPublisher.<DependenciasController.Dato>create();
        when(cliente.consultar("inventario", false)).thenReturn(inventario.mono());
        when(cliente.consultar("precio", false)).thenReturn(precio.mono());
        var servicio = new OrquestacionService(cliente, registro);

        StepVerifier.create(servicio.evaluar(modo, false, false))
                .then(() -> {
                    inventario.assertSubscribers(1);
                    precio.assertSubscribers(1);
                    inventario.emit(new DependenciasController.Dato("inventario", 12));
                    precio.emit(new DependenciasController.Dato("precio", 42));
                })
                .assertNext(resultado -> assertEquals("completo", resultado.estado())).verifyComplete();
        assertEquals(0.0, recuperaciones());
    }

    @Test
    void estrictoCancelaLaDependenciaPendiente() {
        PublisherProbe<DependenciasController.Dato> precio = PublisherProbe.of(Mono.never());
        when(cliente.consultar("inventario", true)).thenReturn(fallaInventario());
        when(cliente.consultar("precio", false)).thenReturn(precio.mono());
        var servicio = new OrquestacionService(cliente, registro);

        StepVerifier.withVirtualTime(() -> servicio.evaluar(Modo.ESTRICTO, true, false))
                .thenAwait(Duration.ofMillis(80))
                .assertNext(resultado -> assertEquals("no_disponible", resultado.estado())).verifyComplete();
        precio.assertWasSubscribed();
        precio.assertWasCancelled();
        assertEquals(1.0, recuperaciones());
    }

    @Test
    void esperarPermiteTerminarLaOtraOperacion() {
        AtomicBoolean termino = new AtomicBoolean();
        when(cliente.consultar("inventario", true)).thenReturn(fallaInventario());
        when(cliente.consultar("precio", false)).thenReturn(Mono.defer(() -> Mono.delay(Duration.ofMillis(180))
                .thenReturn(new DependenciasController.Dato("precio", 42))
                .doOnNext(dato -> termino.set(true))));
        var servicio = new OrquestacionService(cliente, registro);

        StepVerifier.withVirtualTime(() -> servicio.evaluar(Modo.ESPERAR, true, false))
                .expectSubscription().expectNoEvent(Duration.ofMillis(179)).thenAwait(Duration.ofMillis(1))
                .assertNext(resultado -> assertEquals("no_disponible", resultado.estado())).verifyComplete();
        assertTrue(termino.get());
        assertEquals(1.0, recuperaciones());
    }

    @Test
    void parcialConservaElDatoDeLaDependenciaSana() {
        when(cliente.consultar("inventario", true)).thenReturn(fallaInventario());
        when(cliente.consultar("precio", false)).thenReturn(Mono.just(new DependenciasController.Dato("precio", 42)));
        var servicio = new OrquestacionService(cliente, registro);

        StepVerifier.withVirtualTime(() -> servicio.evaluar(Modo.PARCIAL, true, false))
                .thenAwait(Duration.ofMillis(80)).assertNext(resultado -> {
                    assertEquals("parcial", resultado.estado());
                    assertFalse(resultado.resultados().getFirst().ok());
                    assertEquals(42, resultado.resultados().getLast().valor());
                }).verifyComplete();
        assertEquals(1.0, recuperaciones());
    }

    @Test
    void dependenciasEmitenValoresOErrores() {
        var dependencias = new DependenciasController();
        StepVerifier.withVirtualTime(() -> dependencias.inventario(false))
                .thenAwait(Duration.ofMillis(80))
                .expectNext(new DependenciasController.Dato("inventario", 12)).verifyComplete();
        StepVerifier.withVirtualTime(() -> dependencias.precio(true))
                .thenAwait(Duration.ofMillis(180)).expectError().verify();
    }

    private Mono<DependenciasController.Dato> fallaInventario() {
        return Mono.defer(() -> Mono.delay(Duration.ofMillis(80))
                .then(Mono.error(new ClienteDependencias.FallaDependencia("inventario", null))));
    }

    private double recuperaciones() {
        return registro.get("lab.orquestacion.recuperaciones").counter().count();
    }
}

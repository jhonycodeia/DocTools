package com.doctools.springreactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.doctools.springreactive.observabilidad.ObservabilidadController;
import com.doctools.springreactive.persistencia.Producto;
import com.doctools.springreactive.persistencia.ProductoRepository;
import com.doctools.springreactive.persistencia.ProductoService;
import com.doctools.springreactive.persistencia.ProductoSolicitud;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class PersistenciaObservabilidadTest {
    @Mock
    private ProductoRepository repositorio;
    private final BigDecimal precio = new BigDecimal("10.50");
    private final Producto producto = new Producto(1L, "lápiz", precio);
    private final ProductoSolicitud solicitud = new ProductoSolicitud(" lápiz ", precio);

    @Test
    void usaRepositorioParaTodoElCrud() {
        var servicio = new ProductoService(repositorio);
        when(repositorio.findAllByOrderByIdAsc()).thenReturn(Flux.just(producto));
        when(repositorio.findById(1L)).thenReturn(Mono.just(producto));
        when(repositorio.save(new Producto(null, "lápiz", precio))).thenReturn(Mono.just(producto));
        when(repositorio.modificar(1L, "lápiz", precio)).thenReturn(Mono.just(1));
        when(repositorio.borrar(1L)).thenReturn(Mono.just(1));

        StepVerifier.create(servicio.listar()).expectNext(producto).verifyComplete();
        StepVerifier.create(servicio.buscar(1L)).expectNext(producto).verifyComplete();
        StepVerifier.create(servicio.crear(solicitud)).expectNext(producto).verifyComplete();
        StepVerifier.create(servicio.modificar(1L, solicitud)).expectNext(producto).verifyComplete();
        StepVerifier.create(servicio.borrar(1L)).verifyComplete();
        verify(repositorio).save(new Producto(null, "lápiz", precio));
    }

    @Test
    void idDesconocidoSeTraduceA404() {
        var servicio = new ProductoService(repositorio);
        when(repositorio.findById(99L)).thenReturn(Mono.empty());
        when(repositorio.modificar(97L, "lápiz", precio)).thenReturn(Mono.just(0));
        when(repositorio.borrar(98L)).thenReturn(Mono.just(0));

        verificar404(servicio.buscar(99L));
        verificar404(servicio.modificar(97L, solicitud));
        verificar404(servicio.borrar(98L));
        verify(repositorio).findById(99L);
        verify(repositorio).modificar(97L, "lápiz", precio);
        verify(repositorio).borrar(98L);
        verifyNoMoreInteractions(repositorio);
    }

    @Test
    void loteSeDetieneAnteElPrimerError() {
        var servicio = new ProductoService(repositorio);
        var guardados = new AtomicInteger();
        when(repositorio.save(new Producto(null, "lápiz", precio))).thenReturn(Mono.defer(() ->
                guardados.incrementAndGet() == 1 ? Mono.just(producto)
                        : Mono.error(new DuplicateKeyException("duplicado"))));
        var solicitudes = List.of(solicitud, solicitud, new ProductoSolicitud("otro", precio));

        StepVerifier.create(servicio.crearLote(solicitudes)).expectError(DuplicateKeyException.class).verify();
        assertEquals(2, guardados.get());
    }

    @Test
    void micrometerRegistraExitoFallbackYDuracion() {
        SimpleMeterRegistry registro = new SimpleMeterRegistry();
        try {
            var controlador = new ObservabilidadController(registro);
            StepVerifier.withVirtualTime(() -> controlador.operacion(false))
                    .thenAwait(Duration.ofMillis(30))
                    .expectNext(new ObservabilidadController.Medicion("ok")).verifyComplete();
            StepVerifier.withVirtualTime(() -> controlador.operacion(true))
                    .thenAwait(Duration.ofMillis(30))
                    .expectNext(new ObservabilidadController.Medicion("fallback")).verifyComplete();
            assertEquals(1.0, registro.get("lab.operacion.resultados").tag("resultado", "ok").counter().count());
            assertEquals(1.0, registro.get("lab.operacion.resultados").tag("resultado", "fallback").counter().count());
            assertEquals(2, registro.get("lab.operacion.duracion").timer().count());
        } finally {
            registro.close();
        }
    }

    private void verificar404(Mono<?> resultado) {
        StepVerifier.create(resultado).expectErrorSatisfies(error ->
                assertEquals(HttpStatus.NOT_FOUND, ((ResponseStatusException) error).getStatusCode())).verify();
    }
}

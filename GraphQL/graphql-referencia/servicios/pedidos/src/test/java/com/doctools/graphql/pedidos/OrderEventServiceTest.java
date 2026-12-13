package com.doctools.graphql.pedidos;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.Viewer;
import com.doctools.graphql.pedidos.aplicacion.EventWakeups;
import com.doctools.graphql.pedidos.aplicacion.OrderEventService;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.Outbox;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderPlaced;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderStatusChanged;
import com.doctools.graphql.pedidos.dominio.OrderStatus;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class OrderEventServiceTest {

    @Mock Outbox outbox;

    @Test
    void filtraTiposYRecuperaDesdeElCursorExclusivoConAmbitoDeCliente() {
        var now = OffsetDateTime.parse("2026-06-01T12:00:00Z");
        var matching = new OrderStatusChanged(5, "o-1", now, OrderStatus.PLACED, OrderStatus.PAID, 1);
        when(outbox.after(3, "ana", "o-1", 100)).thenReturn(List.of(new OrderPlaced(4, "o-1", now, 100), matching));
        var service = new OrderEventService(outbox, new EventWakeups(), Duration.ofSeconds(1));

        StepVerifier.create(service.statusChanged(new Viewer("ana", false), "o-1", 3L))
                .expectNext(matching)
                .thenCancel()
                .verify(Duration.ofSeconds(5));

        verify(outbox).after(3, "ana", "o-1", 100);
    }

    @Test
    void iniciaEnElUltimoEventoConfirmadoSiElClienteOmiteCursor() {
        var next = new OrderPlaced(9, "o-2", OffsetDateTime.parse("2026-06-01T12:00:00Z"), 100);
        when(outbox.watermark()).thenReturn(8L);
        when(outbox.after(8, null, null, 100)).thenReturn(List.of(next));
        var service = new OrderEventService(outbox, new EventWakeups(), Duration.ofSeconds(1));

        StepVerifier.create(service.events(new Viewer("admin", true), null))
                .expectNext(next)
                .thenCancel()
                .verify(Duration.ofSeconds(5));

        verify(outbox).watermark();
    }
}

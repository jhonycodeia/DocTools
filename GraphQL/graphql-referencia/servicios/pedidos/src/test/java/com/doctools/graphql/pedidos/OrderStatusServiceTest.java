package com.doctools.graphql.pedidos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.doctools.graphql.pedidos.aplicacion.ComandosPedido.ChangeOrderStatusInput;
import com.doctools.graphql.pedidos.aplicacion.OrderStatusService;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.Outbox;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderError;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderErrorCode;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderStatusSuccess;
import com.doctools.graphql.pedidos.dominio.Order;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderStatusChanged;
import com.doctools.graphql.pedidos.dominio.OrderLine;
import com.doctools.graphql.pedidos.dominio.OrderStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderStatusServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC);
    private static final Order ORDER = new Order("o-1", "ana", OrderStatus.PLACED, 0, OffsetDateTime.now(CLOCK),
            new Order.ShippingAddress("Ana", "Calle 1", "Bogotá", "CO", null), 80, "COP");

    @Mock PedidosStore store;
    @Mock Outbox outbox;

    @Test
    void cancelaDevuelveInventarioYEmiteElCambio() {
        when(store.find("o-1", null)).thenReturn(Optional.of(ORDER));
        when(store.compareAndSetStatus("o-1", 0, OrderStatus.CANCELLED)).thenReturn(true);
        when(store.findLines(List.of("o-1"))).thenReturn(Map.of("o-1", List.of(new OrderLine("p-1", 40, 2, "BOG"))));
        when(outbox.nextSequence()).thenReturn(9L);

        var result = service().change(new ChangeOrderStatusInput("o-1", 0, OrderStatus.CANCELLED));

        assertThat(result).isInstanceOfSatisfying(OrderStatusSuccess.class,
                success -> assertThat(success.order().version()).isEqualTo(1));
        verify(store).consumeInventory("p-1", -2);
        verify(outbox).append(new OrderStatusChanged(9, "o-1", OffsetDateTime.now(CLOCK),
                OrderStatus.PLACED, OrderStatus.CANCELLED, 1), "ana");
    }

    @Test
    void informaLaVersionGanadoraSiOtroCambioOcurrioEntreLecturaYEscritura() {
        var paid = new Order("o-1", "ana", OrderStatus.PAID, 1, ORDER.createdAt(), ORDER.shipping(), 80, "COP");
        when(store.find("o-1", null)).thenReturn(Optional.of(ORDER), Optional.of(paid));

        var result = service().change(new ChangeOrderStatusInput("o-1", 0, OrderStatus.CANCELLED));

        assertThat(result).isInstanceOfSatisfying(OrderError.class, error -> {
            assertThat(error.code()).isEqualTo(OrderErrorCode.VERSION_CONFLICT);
            assertThat(error.currentVersion()).isEqualTo(1);
        });
        verifyNoInteractions(outbox);
    }

    @Test
    void validaLaMaquinaDeEstadosAntesDeEscribir() {
        when(store.find("o-1", null)).thenReturn(Optional.of(ORDER));

        var result = service().change(new ChangeOrderStatusInput("o-1", 0, OrderStatus.SHIPPED));

        assertThat(result).isInstanceOfSatisfying(OrderError.class,
                error -> assertThat(error.code()).isEqualTo(OrderErrorCode.INVALID_TRANSITION));
        verify(store, never()).compareAndSetStatus("o-1", 0, OrderStatus.SHIPPED);
        verifyNoInteractions(outbox);
    }

    private OrderStatusService service() {
        return new OrderStatusService(store, outbox, CLOCK);
    }
}

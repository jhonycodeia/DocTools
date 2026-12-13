package com.doctools.graphql.pedidos.aplicacion;

import static com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderErrorCode.INVALID_TRANSITION;
import static com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderErrorCode.ORDER_NOT_FOUND;
import static com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderErrorCode.VERSION_CONFLICT;

import com.doctools.graphql.pedidos.aplicacion.ComandosPedido.ChangeOrderStatusInput;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.Outbox;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.ChangeOrderStatusResult;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderError;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderStatusSuccess;
import com.doctools.graphql.pedidos.dominio.Order;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderStatusChanged;
import com.doctools.graphql.pedidos.dominio.OrderStatus;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ejercicio de actualización optimista y compensación transaccional al cancelar. */
@Service
public class OrderStatusService {

    private final PedidosStore store;
    private final Outbox outbox;
    private final Clock clock;

    public OrderStatusService(PedidosStore store, Outbox outbox, Clock clock) {
        this.store = store;
        this.outbox = outbox;
        this.clock = clock;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ChangeOrderStatusResult change(ChangeOrderStatusInput input) {
        Order order = store.find(input.orderId(), null).orElse(null);
        if (order == null) {
            return OrderError.withVersion(ORDER_NOT_FOUND, "Pedido inexistente.", null);
        }
        if (order.version() != input.expectedVersion()) {
            return versionConflict(order.version());
        }
        if (!order.status().allows(input.status())) {
            return OrderError.withVersion(INVALID_TRANSITION, "La transición no está permitida.", order.version());
        }
        if (!store.compareAndSetStatus(order.id(), order.version(), input.status())) {
            Integer winningVersion = store.find(order.id(), null).map(Order::version).orElse(null);
            return versionConflict(winningVersion);
        }

        if (input.status() == OrderStatus.CANCELLED) {
            store.findLines(List.of(order.id())).getOrDefault(order.id(), List.of()).stream()
                    .sorted(Comparator.comparing(line -> line.productId()))
                    .forEach(line -> store.consumeInventory(line.productId(), -line.quantity()));
        }

        var changed = new Order(order.id(), order.customer(), input.status(), order.version() + 1,
                order.createdAt(), order.shipping(), order.totalCents(), order.currency());
        outbox.append(new OrderStatusChanged(outbox.nextSequence(), order.id(), OffsetDateTime.now(clock),
                order.status(), changed.status(), changed.version()), order.customer());
        return new OrderStatusSuccess(changed);
    }

    private static OrderError versionConflict(Integer currentVersion) {
        return OrderError.withVersion(VERSION_CONFLICT, "Recarga el pedido y vuelve a intentarlo.", currentVersion);
    }
}

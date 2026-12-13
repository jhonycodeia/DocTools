package com.doctools.graphql.pedidos.dominio;

import java.time.OffsetDateTime;

/** Contrato común del historial, con dos hechos diferenciados para fragmentos GraphQL. */
public sealed interface OrderEvent permits OrderEvent.OrderPlaced, OrderEvent.OrderStatusChanged {

    long sequence();

    String orderId();

    OffsetDateTime occurredAt();

    OrderEventKind getKind();

    enum OrderEventKind {
        PLACED,
        STATUS_CHANGED
    }

    record OrderPlaced(long sequence, String orderId, OffsetDateTime occurredAt, long totalCents)
            implements OrderEvent {

        @Override
        public OrderEventKind getKind() {
            return OrderEventKind.PLACED;
        }
    }

    record OrderStatusChanged(
            long sequence, String orderId, OffsetDateTime occurredAt,
            OrderStatus previousStatus, OrderStatus status, int version) implements OrderEvent {

        @Override
        public OrderEventKind getKind() {
            return OrderEventKind.STATUS_CHANGED;
        }
    }
}

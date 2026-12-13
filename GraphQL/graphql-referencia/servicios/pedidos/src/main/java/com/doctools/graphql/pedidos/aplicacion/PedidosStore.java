package com.doctools.graphql.pedidos.aplicacion;

import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderFilter;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderSalesRow;
import com.doctools.graphql.pedidos.dominio.Order;
import com.doctools.graphql.pedidos.dominio.OrderEvent;
import com.doctools.graphql.pedidos.dominio.OrderLine;
import com.doctools.graphql.pedidos.dominio.OrderStatus;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Puerto de persistencia de pedidos con lecturas agrupadas y escrituras transaccionales. */
public interface PedidosStore {

    Optional<Order> find(String id, String owner);

    List<Order> findAll(String owner, OrderFilter filter, int limit);

    Map<String, List<OrderLine>> findLines(Collection<String> orderIds);

    List<OrderSalesRow> salesReport(OffsetDateTime createdSince, int limit);

    Optional<CheckoutClaim> findClaim(String customer, String key);

    /**
     * Registra la clave antes de cualquier reserva. Devuelve falso si la clave ya existe.
     * La transacción que perdió la carrera termina antes de recuperar el pedido ganador.
     */
    boolean tryClaim(String customer, String key, CheckoutClaim claim);

    Optional<OfferSnapshot> lockOffer(String productId);

    void consumeInventory(String productId, int units);

    void insertOrder(Order order, List<OrderLine> lines);

    boolean compareAndSetStatus(String id, int expectedVersion, OrderStatus status);

    record CheckoutClaim(String requestHash, String orderId) {
    }

    record OfferSnapshot(String productId, int unitPriceCents, String warehouseCode, int available) {
    }

    /** El historial transaccional también es la bandeja de salida de Kafka. */
    interface Outbox {

        long nextSequence();

        void append(OrderEvent event, String customer);

        long watermark();

        List<OrderEvent> after(long sequence, String owner, String orderId, int limit);

        List<OrderEvent> unpublished(int limit);

        void markPublished(long sequence, OffsetDateTime at);
    }
}

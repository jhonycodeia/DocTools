package com.doctools.graphql.pedidos.aplicacion;

import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderEventKind;
import com.doctools.graphql.pedidos.dominio.OrderStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;

/** Filtros, permisos de lectura y vistas tabulares admitidos por las consultas. */
public final class ConsultasPedido {

    private ConsultasPedido() {
    }

    /** El ámbito de lectura es el cliente autenticado, o todos para el rol administrativo. */
    public record Viewer(String name, boolean admin) {

        public String ownerFilter() {
            return admin ? null : name;
        }
    }

    public enum OrderSort {
        NEWEST,
        OLDEST,
        TOTAL_DESC
    }

    public record OrderFilter(OrderStatus status, OffsetDateTime createdSince, OrderSort sort) {

        public static OrderFilter defaults() {
            return new OrderFilter(null, null, OrderSort.NEWEST);
        }
    }

    public record SalesReportFilter(OffsetDateTime createdSince, @Min(1) @Max(100) Integer limit) {
    }

    public record OrderSalesRow(String productId, long orderCount, long units, long totalCents, long salesRank) {
    }

    public record OrderEventFilter(
            @Size(max = 100) String orderId, List<OrderEventKind> kinds, @Min(0) Long afterSequence) {
    }
}

package com.doctools.graphql.pedidos.dominio;

import java.time.OffsetDateTime;

/** Cabecera de la compra. Las líneas se proyectan por separado para agrupar consultas GraphQL. */
public record Order(
        String id, String customer, OrderStatus status, int version,
        OffsetDateTime createdAt, ShippingAddress shipping, long totalCents, String currency) {

    /** Datos de entrega conservados en el momento de crear el pedido. */
    public record ShippingAddress(
            String recipient, String street, String city, String country, String instructions) {
    }
}

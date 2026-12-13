package com.doctools.graphql.pedidos.dominio;

/** Línea inmutable con el precio que se aplicó al confirmar la compra. */
public record OrderLine(
        String productId, int unitPriceCents, int quantity, String warehouseCode) {

    public long getSubtotalCents() {
        return (long) unitPriceCents * quantity;
    }
}

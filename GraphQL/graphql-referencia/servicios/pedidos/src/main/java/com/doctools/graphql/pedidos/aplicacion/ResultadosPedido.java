package com.doctools.graphql.pedidos.aplicacion;

import com.doctools.graphql.pedidos.dominio.Order;

/** Resultados de negocio tipados que las uniones GraphQL exponen al cliente. */
public final class ResultadosPedido {

    private ResultadosPedido() {
    }

    public sealed interface CheckoutResult permits CheckoutSuccess, OrderError {
    }

    public sealed interface ChangeOrderStatusResult permits OrderStatusSuccess, OrderError {
    }

    public record CheckoutSuccess(Order order, boolean replayed) implements CheckoutResult {
    }

    public record OrderStatusSuccess(Order order) implements ChangeOrderStatusResult {
    }

    public record OrderError(OrderErrorCode code, String message, String productId, Integer currentVersion)
            implements CheckoutResult, ChangeOrderStatusResult {

        public static OrderError withProduct(OrderErrorCode code, String message, String productId) {
            return new OrderError(code, message, productId, null);
        }

        public static OrderError withVersion(OrderErrorCode code, String message, Integer currentVersion) {
            return new OrderError(code, message, null, currentVersion);
        }
    }

    public enum OrderErrorCode {
        IDEMPOTENCY_CONFLICT,
        PRODUCT_UNAVAILABLE,
        INSUFFICIENT_STOCK,
        ORDER_NOT_FOUND,
        VERSION_CONFLICT,
        INVALID_TRANSITION
    }
}

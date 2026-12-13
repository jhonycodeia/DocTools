package com.doctools.graphql.pedidos.aplicacion;

import com.doctools.graphql.pedidos.dominio.Order.ShippingAddress;
import com.doctools.graphql.pedidos.dominio.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Entrada de los casos de uso con validación de tamaño, formato y objetos anidados. */
public final class ComandosPedido {

    private ComandosPedido() {
    }

    public record CheckoutInput(
            @NotBlank @Size(max = 100) String idempotencyKey,
            @NotNull @Valid ShippingInput shipping,
            @NotNull @Size(min = 1, max = 20) List<@NotNull @Valid CheckoutLineInput> items) {
    }

    public record ShippingInput(
            @NotBlank @Size(max = 120) String recipient,
            @NotBlank @Size(max = 180) String street,
            @NotBlank @Size(max = 120) String city,
            @NotNull @Pattern(regexp = "[A-Z]{2}") String country,
            @Size(max = 250) String instructions) {

        public ShippingAddress toAddress() {
            return new ShippingAddress(recipient, street, city, country, instructions);
        }
    }

    public record CheckoutLineInput(
            @NotBlank @Size(max = 100) String productId, @Min(1) @Max(20) int quantity) {
    }

    public record ChangeOrderStatusInput(
            @NotBlank @Size(max = 100) String orderId, @Min(0) int expectedVersion,
            @NotNull OrderStatus status) {
    }
}

package com.doctools.graphql.catalogo.dominio;

import java.math.BigDecimal;
import java.util.Objects;

/** Importe exacto y moneda. El catálogo exige cantidades mayores o iguales que cero. */
public record Money(BigDecimal amount, CurrencyCode currency) {

    public Money {
        Objects.requireNonNull(amount, "El importe es obligatorio.");
        Objects.requireNonNull(currency, "La moneda es obligatoria.");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("El importe del catálogo debe ser positivo o cero.");
        }
    }
}

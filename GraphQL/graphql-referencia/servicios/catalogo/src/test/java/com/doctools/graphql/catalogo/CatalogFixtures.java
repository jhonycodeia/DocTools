package com.doctools.graphql.catalogo;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.doctools.graphql.catalogo.dominio.CurrencyCode;
import com.doctools.graphql.catalogo.dominio.Money;
import com.doctools.graphql.catalogo.dominio.Product;
import com.doctools.graphql.catalogo.dominio.ProductStatus;

/** Datos deterministas para las pruebas unitarias de los ejercicios. */
public final class CatalogFixtures {

    private CatalogFixtures() {
    }

    public static Product product(String id, String amount, int stock, long version) {
        return new Product(id, "SKU-" + id, "Producto " + id, "Descripción anterior",
                new Money(new BigDecimal(amount), CurrencyCode.COP), 100,
                "BOG-01", stock, ProductStatus.ACTIVE, version, OffsetDateTime.parse("2026-01-01T08:00:00Z"),
                UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"), "c-peripherals", "b-andes");
    }
}

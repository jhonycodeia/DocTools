package com.doctools.graphql.catalogo.dominio;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Producto del catálogo. Conserva las claves de asociación para resolver las relaciones a demanda. */
public record Product(
        String id,
        String sku,
        String name,
        String description,
        Money price,
        int weightGrams,
        String warehouseCode,
        int stock,
        ProductStatus status,
        long version,
        OffsetDateTime createdAt,
        UUID trackingId,
        String categoryId,
        String brandId) implements CatalogNode {

    /** La disponibilidad exige existencias y estado comercial activo. */
    public boolean inStock() {
        return status == ProductStatus.ACTIVE && stock > 0;
    }
}

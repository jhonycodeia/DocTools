package com.doctools.graphql.catalogo.aplicacion.consulta;

import java.math.BigDecimal;
import java.util.List;

import com.doctools.graphql.catalogo.dominio.CurrencyCode;
import com.doctools.graphql.catalogo.dominio.Product;
import com.doctools.graphql.catalogo.dominio.ProductStatus;

/** Parámetros y proyecciones independientes de la capa de transporte para la consulta paginada. */
public final class ProductQuery {

    private ProductQuery() {
    }

    /** Cada orden emplea ID como desempate. */
    public enum Order {
        ID_ASC, PRICE_ASC, PRICE_DESC, NAME_ASC
    }

    /** Los parámetros nulos se omiten. Una lista vacía significa ningún estado. */
    public record Filter(
            String text,
            String categoryId,
            String brandId,
            List<ProductStatus> statuses,
            BigDecimal minimumPrice,
            BigDecimal maximumPrice,
            CurrencyCode currency,
            Boolean inStock) {

        public static final Filter NONE = new Filter(null, null, null, null, null, null, null, null);
    }

    /** Posición decodificada con la clave primaria y el primer criterio de orden. */
    public record Position(String id, String sortValue) {
    }

    /** Solicitud de página desde una posición exclusiva. */
    public record Page(int first, String after) {
    }

    /** Borde con cursor propio, al estilo de una conexión Relay. */
    public record Edge(String cursor, Product node) {
    }

    /** Metadatos comprensibles incluso para una página vacía. */
    public record PageInfo(boolean hasNextPage, boolean hasPreviousPage, String startCursor, String endCursor) {
    }

    /** Resultado paginado y total de elementos que satisfacen el filtro. */
    public record Connection(List<Edge> edges, PageInfo pageInfo, long totalCount) {
    }
}

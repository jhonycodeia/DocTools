package com.doctools.graphql.catalogo.aplicacion.mutacion;

import java.util.List;

import com.doctools.graphql.catalogo.dominio.Money;
import com.doctools.graphql.catalogo.dominio.Product;
import com.doctools.graphql.catalogo.dominio.ProductStatus;

/** Comandos y resultados de negocio para las escrituras del catálogo. */
public final class CatalogCommands {

    private CatalogCommands() {
    }

    /** Campos necesarios para crear un producto y registrar sus existencias iniciales. */
    public record Create(
            String sku, String name, String description, String categoryId, String brandId, Money price,
            String warehouseCode, int stock, int weightGrams, ProductStatus status) {
    }

    /** Representa las tres posibilidades de la descripción mediante un indicador de presencia. */
    public record Patch(
            String name, boolean descriptionPresent, String description, Money price, ProductStatus status) {
    }

    /** Delta de reposición o descuento que solo aplica a la versión observada por el cliente. */
    public record Adjust(String productId, long expectedVersion, int delta) {
    }

    /** Motivos esperados de rechazo. Se publican como enum en el contrato GraphQL. */
    public enum CatalogProblemCode {
        NOT_FOUND, UNKNOWN_CATEGORY, UNKNOWN_BRAND, DUPLICATE_SKU, VERSION_CONFLICT, INVALID_STOCK
    }

    /** Tipos discriminados para el resultado de un ajuste. */
    public sealed interface StockResult permits CatalogProblem, StockAdjusted {
    }

    /** El cliente puede corregir el problema y reintentar; la versión actual solo aplica a conflictos. */
    public record CatalogProblem(CatalogProblemCode code, String message, Long currentVersion) implements StockResult {

        public CatalogProblem(CatalogProblemCode code, String message) {
            this(code, message, null);
        }
    }

    /** Evidencia de un ajuste exitoso y nuevo estado del producto. */
    public record StockAdjusted(int previousStock, int currentStock, Product product) implements StockResult {
    }

    /** Resultado de alta o modificación con problemas esperados como datos. */
    public record CatalogMutationPayload(Product product, List<CatalogProblem> problems) {

        public static CatalogMutationPayload success(Product product) {
            return new CatalogMutationPayload(product, List.of());
        }

        public static CatalogMutationPayload rejected(CatalogProblem problem) {
            return new CatalogMutationPayload(null, List.of(problem));
        }
    }

    /** Resultado de importación atómica. */
    public record ImportProductsPayload(List<Product> products, List<CatalogProblem> problems) {
    }

    /** Evento local que permite invalidar el caché una vez confirmada la escritura. */
    public record ProductUpdated(String id) {
    }
}

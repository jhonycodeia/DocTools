package com.doctools.graphql.catalogo.aplicacion.reporte;

import java.math.BigDecimal;
import java.util.List;

import com.doctools.graphql.catalogo.dominio.CurrencyCode;

/** Proyección de solo lectura para reportes de inventario en una moneda única. */
public record CatalogReport(
        CurrencyCode currency,
        List<CategoryReportRow> categories,
        List<InventoryRankRow> inventoryRanking,
        BigDecimal totalStockValue) {

    /** Selección de moneda, cantidad mínima y alcance comercial del reporte. */
    public record Filter(CurrencyCode currency, int minimumProducts, boolean activeOnly) {
        public static final Filter DEFAULT = new Filter(CurrencyCode.COP, 0, true);
    }

    /** Agregación por categoría con promedio nulo cuando todavía no hay productos. */
    public record CategoryReportRow(
            String categoryId, String categoryName, long productCount,
            long units, BigDecimal stockValue, BigDecimal averagePrice) {
    }

    /** Ventana de ranking y resultado del cálculo de la subconsulta. */
    public record InventoryRankRow(
            String productId, String categoryName, String sku, BigDecimal unitPrice,
            int units, long rankInCategory, boolean aboveCategoryAverage) {
    }
}

package com.doctools.graphql.catalogo.aplicacion.reporte;

import java.util.List;

/** Puerto especializado para no forzar un reporte analítico al modelo de escritura. */
public interface CatalogReportStore {

    List<CatalogReport.CategoryReportRow> categories(CatalogReport.Filter filter);

    List<CatalogReport.InventoryRankRow> inventoryRanking(CatalogReport.Filter filter);
}

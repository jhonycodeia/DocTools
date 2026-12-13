package com.doctools.graphql.catalogo.aplicacion.reporte;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Compone las proyecciones analíticas y mantiene una misma instantánea de lectura. */
@Service
public class EjercicioReportesCatalogo {

    private final CatalogReportStore store;

    public EjercicioReportesCatalogo(CatalogReportStore store) {
        this.store = store;
    }

    /** El total y el ranking se limitan a las categorías aceptadas por el filtro. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CatalogReport report(CatalogReport.Filter filter) {
        List<CatalogReport.CategoryReportRow> categories = store.categories(filter);
        BigDecimal total = categories.stream()
                .map(CatalogReport.CategoryReportRow::stockValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CatalogReport(filter.currency(), categories, store.inventoryRanking(filter), total);
    }
}

package com.doctools.graphql.catalogo.aplicacion.reporte;

import java.math.BigDecimal;
import java.util.List;

import com.doctools.graphql.catalogo.dominio.CurrencyCode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Verifica la composición del reporte usando un puerto independiente del motor SQL. */
@ExtendWith(MockitoExtension.class)
class EjercicioReportesCatalogoTest {

    @Mock
    CatalogReportStore store;

    @Test
    void sumaProyeccionesSinPerderEscalaYConservaElRanking() {
        CatalogReport.Filter filter = new CatalogReport.Filter(CurrencyCode.USD, 0, true);
        var category = new CatalogReport.CategoryReportRow(
                "c-a", "Primera", 1, 2, new BigDecimal("21.10"), new BigDecimal("10.55"));
        var another = new CatalogReport.CategoryReportRow(
                "c-b", "Segunda", 1, 1, new BigDecimal("5.12"), new BigDecimal("5.12"));
        var rank = new CatalogReport.InventoryRankRow("p-test", "Primera", "SKU-1", new BigDecimal("10.55"),
                2, 1, false);
        when(store.categories(filter)).thenReturn(List.of(category, another));
        when(store.inventoryRanking(filter)).thenReturn(List.of(rank));

        CatalogReport report = new EjercicioReportesCatalogo(store).report(filter);

        assertThat(report.currency()).isEqualTo(CurrencyCode.USD);
        assertThat(report.totalStockValue()).isEqualByComparingTo("26.22");
        assertThat(report.categories()).containsExactly(category, another);
        assertThat(report.inventoryRanking()).containsExactly(rank);
    }
}

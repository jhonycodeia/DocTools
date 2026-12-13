package com.doctools.graphql.catalogo.adaptador.graphql;

import java.util.Optional;

import com.doctools.graphql.catalogo.aplicacion.reporte.CatalogReport;
import com.doctools.graphql.catalogo.aplicacion.reporte.EjercicioReportesCatalogo;
import com.doctools.graphql.catalogo.aplicacion.tipos.EjercicioEscalaresCatalogo;
import com.doctools.graphql.catalogo.aplicacion.tipos.EjercicioEscalaresCatalogo.ScalarExample;
import com.doctools.graphql.catalogo.aplicacion.tipos.EjercicioEscalaresCatalogo.ScalarValues;
import com.doctools.graphql.catalogo.dominio.CurrencyCode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/** Expone un reporte analítico y una operación para inspeccionar coerción de tipos. */
@Controller
public class ReportesYTiposCatalogoController {

    private final EjercicioReportesCatalogo reports;
    private final EjercicioEscalaresCatalogo scalars;

    public ReportesYTiposCatalogoController(EjercicioReportesCatalogo reports, EjercicioEscalaresCatalogo scalars) {
        this.reports = reports;
        this.scalars = scalars;
    }

    @QueryMapping
    public CatalogReport catalogReport(@Argument Optional<@Valid ReportFilter> filter) {
        CatalogReport.Filter criteria = filter.map(ReportFilter::toFilter).orElse(CatalogReport.Filter.DEFAULT);
        return reports.report(criteria);
    }

    @QueryMapping
    public ScalarExample echoScalars(@Argument ScalarValues input) {
        return scalars.describe(input);
    }

    /** Un filtro opcional recae en las reglas predeterminadas del caso de uso. */
    public record ReportFilter(CurrencyCode currency, @PositiveOrZero int minimumProducts, boolean activeOnly) {

        CatalogReport.Filter toFilter() {
            return new CatalogReport.Filter(currency, minimumProducts, activeOnly);
        }
    }
}

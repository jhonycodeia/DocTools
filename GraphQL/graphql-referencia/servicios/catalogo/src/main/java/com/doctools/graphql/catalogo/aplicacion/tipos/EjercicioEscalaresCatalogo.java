package com.doctools.graphql.catalogo.aplicacion.tipos;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.doctools.graphql.catalogo.dominio.ProductStatus;

import org.springframework.stereotype.Service;

/** Conserva los valores coercionados y materializa las cuatro formas de nulabilidad de listas. */
@Service
public class EjercicioEscalaresCatalogo {

    public ScalarExample describe(ScalarValues values) {
        List<String> nonNullItems = values.optionalListOfRequiredItems() == null
                ? List.of() : List.copyOf(values.optionalListOfRequiredItems());
        return new ScalarExample(values, nonNullItems);
    }

    /** Valores GraphQL tras aplicar los defaults y los coercionadores de cada escalar. */
    public record ScalarValues(
            String id, String text, int count, double rating, boolean active, String optionalText,
            LocalDate date, OffsetDateTime timestamp, BigDecimal exactAmount, Long largeCount, UUID traceId,
            URL website, Object metadata, ProductStatus status, List<String> optionalList,
            List<String> requiredList, List<String> optionalListOfRequiredItems, List<List<Integer>> matrix) {
    }

    /** Proyección con una lista exterior obligatoria y elementos también obligatorios. */
    public record ScalarExample(ScalarValues values, List<String> requiredListOfRequiredItems) {
        public String id() { return values.id(); }

        public String text() { return values.text(); }

        public int count() { return values.count(); }

        public double rating() { return values.rating(); }

        public boolean active() { return values.active(); }

        public String optionalText() { return values.optionalText(); }

        public LocalDate date() { return values.date(); }

        public OffsetDateTime timestamp() { return values.timestamp(); }

        public BigDecimal exactAmount() { return values.exactAmount(); }

        public Long largeCount() { return values.largeCount(); }

        public UUID traceId() { return values.traceId(); }

        public URL website() { return values.website(); }

        public Object metadata() { return values.metadata(); }

        public ProductStatus status() { return values.status(); }

        public List<String> optionalList() { return values.optionalList(); }

        public List<String> requiredList() { return values.requiredList(); }

        public List<String> optionalListOfRequiredItems() { return values.optionalListOfRequiredItems(); }

        public List<List<Integer>> matrix() { return values.matrix(); }
    }
}

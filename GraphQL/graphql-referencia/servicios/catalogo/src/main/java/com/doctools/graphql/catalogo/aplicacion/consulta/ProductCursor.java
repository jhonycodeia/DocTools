package com.doctools.graphql.catalogo.aplicacion.consulta;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import com.doctools.graphql.catalogo.aplicacion.CatalogInputException;
import com.doctools.graphql.catalogo.dominio.Product;

/** Codificación opaca de la posición. El cursor nunca se concatena al SQL. */
final class ProductCursor {

    private static final String FORMAT_VERSION = "1";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private ProductCursor() {
    }

    static String encode(ProductQuery.Order order, Product product) {
        String sortValue = switch (order) {
            case ID_ASC -> product.id();
            case PRICE_ASC, PRICE_DESC -> product.price().amount().toPlainString();
            case NAME_ASC -> product.name();
        };
        return String.join(".", FORMAT_VERSION, order.name(), base64(product.id()), base64(sortValue));
    }

    static ProductQuery.Position decode(ProductQuery.Order order, String cursor) {
        if (cursor == null) {
            return null;
        }
        try {
            String[] parts = cursor.split("\\.", -1);
            if (parts.length != 4 || !FORMAT_VERSION.equals(parts[0]) || !order.name().equals(parts[1])) {
                throw new IllegalArgumentException();
            }
            String id = fromBase64(parts[2]);
            String value = fromBase64(parts[3]);
            if (order == ProductQuery.Order.PRICE_ASC || order == ProductQuery.Order.PRICE_DESC) {
                BigDecimal amount = new BigDecimal(value);
                if (amount.scale() < 0 || amount.scale() > 4 || amount.precision() > 19 || amount.signum() < 0) {
                    throw new IllegalArgumentException();
                }
            }
            if (!id.startsWith("p-") || id.length() > 64 || value.isBlank() || value.length() > 120) {
                throw new IllegalArgumentException();
            }
            return new ProductQuery.Position(id, value);
        }
        catch (IllegalArgumentException invalid) {
            throw new CatalogInputException("Cursor inválido o generado para otro orden.", invalid);
        }
    }

    private static String base64(String value) {
        return ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String fromBase64(String value) {
        return new String(DECODER.decode(value), StandardCharsets.UTF_8);
    }
}

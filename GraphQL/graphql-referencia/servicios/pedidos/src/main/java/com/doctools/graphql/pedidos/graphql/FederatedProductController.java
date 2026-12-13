package com.doctools.graphql.pedidos.graphql;

import com.doctools.graphql.pedidos.aplicacion.ShippingQuoteService;
import com.doctools.graphql.pedidos.dominio.OrderLine;
import org.springframework.graphql.data.federation.EntityMapping;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

/** Demuestra hidratación de entidades Apollo, campos aportados y dependencias entre subgrafos. */
@Controller
public class FederatedProductController {

    private final ShippingQuoteService shipping;

    public FederatedProductController(ShippingQuoteService shipping) {
        this.shipping = shipping;
    }

    @EntityMapping("Product")
    public Product productEntity(@Argument String id, @Argument Integer weightGrams) {
        // Router añade el peso a la representación al resolver el campo con @requires.
        return new Product(id, weightGrams, null);
    }

    @SchemaMapping(typeName = "OrderLine", field = "product")
    public Product product(OrderLine line) {
        // @provides aprovecha la bodega de la réplica de oferta de este pedido.
        return new Product(line.productId(), null, line.warehouseCode());
    }

    @SchemaMapping(typeName = "Product", field = "shippingEstimateCents")
    public Integer shippingEstimateCents(Product reference) {
        return shipping.estimate(reference.weightGrams());
    }

    /** Proyección parcial de Product cuyo contenido varía según el recorrido federado. */
    public record Product(String id, Integer weightGrams, String warehouseCode) {
    }
}

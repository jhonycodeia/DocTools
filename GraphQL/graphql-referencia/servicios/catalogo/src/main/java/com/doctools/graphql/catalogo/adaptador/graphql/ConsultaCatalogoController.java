package com.doctools.graphql.catalogo.adaptador.graphql;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.doctools.graphql.catalogo.aplicacion.CatalogInputException;
import com.doctools.graphql.catalogo.aplicacion.consulta.EjercicioConsultaCatalogo;
import com.doctools.graphql.catalogo.aplicacion.consulta.ProductQuery;
import com.doctools.graphql.catalogo.dominio.CatalogNode;
import com.doctools.graphql.catalogo.dominio.Category;
import com.doctools.graphql.catalogo.dominio.CurrencyCode;
import com.doctools.graphql.catalogo.dominio.Product;
import com.doctools.graphql.catalogo.dominio.ProductStatus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import org.springframework.graphql.data.federation.EntityMapping;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/** Traduce los argumentos GraphQL a casos de uso de lectura y representa entidades para Apollo. */
@Controller
public class ConsultaCatalogoController {

    private final EjercicioConsultaCatalogo catalog;

    public ConsultaCatalogoController(EjercicioConsultaCatalogo catalog) {
        this.catalog = catalog;
    }

    @QueryMapping
    public Product product(@Argument @Valid ProductLocator by) {
        if ((by.id() == null) == (by.sku() == null)) {
            throw new CatalogInputException("Especifica exactamente uno de id o sku.");
        }
        return by.id() == null ? catalog.productBySku(by.sku()) : catalog.productById(by.id());
    }

    @QueryMapping
    public Product legacyProduct(@Argument @NotBlank @Size(max = 64) String id) {
        return catalog.productById(id);
    }

    @QueryMapping
    public ProductQuery.Connection products(
            @Argument @Valid ProductFilter filter, @Argument ProductQuery.Order order, @Argument @Valid PageInput page) {
        ProductQuery.Filter criteria = filter == null ? ProductQuery.Filter.NONE : filter.toFilter();
        return catalog.page(criteria, order, new ProductQuery.Page(page.first(), page.after()));
    }

    @QueryMapping
    public Category category(@Argument @NotBlank @Size(max = 64) String id) {
        return catalog.category(id);
    }

    @QueryMapping
    public List<Category> categories(@Argument @Size(max = 64) String parentId) {
        return catalog.categories(parentId);
    }

    @QueryMapping
    public CatalogNode catalogNode(@Argument @NotBlank @Size(max = 64) String id) {
        return catalog.node(id);
    }

    @QueryMapping
    public List<CatalogNode> searchCatalog(
            @Argument @NotBlank @Size(max = 120) String text, @Argument @Min(1) @Max(30) int first) {
        return catalog.search(text, first);
    }

    /** Identidad federada en lote, con posiciones de respuesta correspondientes a las representaciones de Apollo. */
    @EntityMapping("Product")
    public List<Product> federatedProducts(@Argument("id") List<String> ids) {
        Map<String, Product> products = catalog.productsByIds(ids);
        return ids.stream().map(products::get).toList();
    }

    /** GraphQL valida que exactamente un miembro de este input esté presente. */
    public record ProductLocator(@Size(max = 64) String id, @Size(max = 32) String sku) {
    }

    /** Restricciones de tamaño y rango en la frontera del catálogo. */
    public record ProductFilter(
            @Size(max = 120) String text,
            @Size(max = 64) String categoryId,
            @Size(max = 64) String brandId,
            @Size(max = 3) List<ProductStatus> statuses,
            @PositiveOrZero BigDecimal minimumPrice,
            @PositiveOrZero BigDecimal maximumPrice,
            CurrencyCode currency,
            Boolean inStock) {

        ProductQuery.Filter toFilter() {
            return new ProductQuery.Filter(text, categoryId, brandId, statuses, minimumPrice, maximumPrice,
                    currency, inStock);
        }
    }

    /** Limita el costo del recorrido y descarta cursores excesivos antes de decodificarlos. */
    public record PageInput(@Min(1) @Max(50) int first, @Size(max = 1024) String after) {
    }
}

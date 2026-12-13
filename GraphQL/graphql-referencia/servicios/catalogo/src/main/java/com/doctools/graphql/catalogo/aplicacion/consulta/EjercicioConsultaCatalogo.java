package com.doctools.graphql.catalogo.aplicacion.consulta;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.doctools.graphql.catalogo.aplicacion.CatalogInputException;
import com.doctools.graphql.catalogo.dominio.Brand;
import com.doctools.graphql.catalogo.dominio.CatalogNode;
import com.doctools.graphql.catalogo.dominio.Category;
import com.doctools.graphql.catalogo.dominio.Product;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Demuestra búsquedas por clave, selecciones profundas, batching y paginación por cursor. */
@Service
public class EjercicioConsultaCatalogo {

    public static final String PRODUCT_CACHE = "catalogo-productos";

    private final CatalogReadStore store;

    public EjercicioConsultaCatalogo(CatalogReadStore store) {
        this.store = store;
    }

    /** Cachea la representación pública tras una lectura por ID. Omite los resultados ausentes. */
    @Cacheable(cacheNames = PRODUCT_CACHE, key = "#id", unless = "#result == null")
    public Product productById(String id) {
        return store.productById(id).orElse(null);
    }

    public Product productBySku(String sku) {
        return store.productBySku(sku).orElse(null);
    }

    public Map<String, Product> productsByIds(Collection<String> ids) {
        return store.productsByIds(ids);
    }

    public Category category(String id) {
        return store.categoriesByIds(List.of(id)).get(id);
    }

    public List<Category> categories(String parentId) {
        return store.categoriesUnder(parentId);
    }

    /** Resuelve el tipo concreto por el prefijo controlado por el catálogo. */
    public CatalogNode node(String id) {
        if (id.startsWith("p-")) {
            return store.productById(id).orElse(null);
        }
        if (id.startsWith("c-")) {
            return category(id);
        }
        if (id.startsWith("b-")) {
            return store.brandsByIds(List.of(id)).get(id);
        }
        return null;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<CatalogNode> search(String text, int first) {
        return store.search(text.strip(), first);
    }

    /** Lee un elemento adicional para determinar si hay otra página. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ProductQuery.Connection page(ProductQuery.Filter filter, ProductQuery.Order order, ProductQuery.Page page) {
        verifyPriceRange(filter);
        ProductQuery.Position after = ProductCursor.decode(order, page.after());
        List<Product> rows = store.products(filter, order, after, page.first() + 1);
        boolean hasNext = rows.size() > page.first();
        List<ProductQuery.Edge> edges = rows.stream()
                .limit(page.first())
                .map(product -> new ProductQuery.Edge(ProductCursor.encode(order, product), product))
                .toList();
        String start = edges.isEmpty() ? null : edges.getFirst().cursor();
        String end = edges.isEmpty() ? null : edges.getLast().cursor();

        return new ProductQuery.Connection(
                edges, new ProductQuery.PageInfo(hasNext, after != null, start, end), store.count(filter));
    }

    public Map<String, Category> categoriesByIds(Collection<String> ids) {
        return store.categoriesByIds(ids);
    }

    public Map<String, Brand> brandsByIds(Collection<String> ids) {
        return store.brandsByIds(ids);
    }

    public Map<String, List<Category>> childrenByParentIds(Collection<String> ids) {
        return store.childrenByParentIds(ids);
    }

    public Map<String, List<Product>> productsByCategoryIds(Collection<String> ids) {
        return store.productsByCategoryIds(ids);
    }

    public Map<String, List<Product>> productsByBrandIds(Collection<String> ids) {
        return store.productsByBrandIds(ids);
    }

    public Map<String, List<Product>> relatedByProductIds(Collection<String> ids) {
        return store.relatedByProductIds(ids);
    }

    private void verifyPriceRange(ProductQuery.Filter filter) {
        if (filter.minimumPrice() != null && filter.maximumPrice() != null
                && filter.minimumPrice().compareTo(filter.maximumPrice()) > 0) {
            throw new CatalogInputException("minimumPrice debe ser menor o igual que maximumPrice.");
        }
    }
}

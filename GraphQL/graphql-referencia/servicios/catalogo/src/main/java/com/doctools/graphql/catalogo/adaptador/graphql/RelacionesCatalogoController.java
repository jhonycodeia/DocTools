package com.doctools.graphql.catalogo.adaptador.graphql;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import com.doctools.graphql.catalogo.aplicacion.consulta.EjercicioConsultaCatalogo;
import com.doctools.graphql.catalogo.dominio.Brand;
import com.doctools.graphql.catalogo.dominio.Category;
import com.doctools.graphql.catalogo.dominio.Product;

import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.stereotype.Controller;

/** Resuelve relaciones por nivel. DataLoader agrupa la selección de varios padres en una llamada. */
@Controller
public class RelacionesCatalogoController {

    private static final int MAX_BATCH_SIZE = 100;

    private final EjercicioConsultaCatalogo catalog;

    public RelacionesCatalogoController(EjercicioConsultaCatalogo catalog) {
        this.catalog = catalog;
    }

    @BatchMapping(typeName = "Product", maxBatchSize = MAX_BATCH_SIZE)
    public Map<Product, Category> category(List<Product> products) {
        return batch(products, Product::categoryId, catalog::categoriesByIds, null);
    }

    @BatchMapping(typeName = "Product", maxBatchSize = MAX_BATCH_SIZE)
    public Map<Product, Brand> brand(List<Product> products) {
        return batch(products, Product::brandId, catalog::brandsByIds, null);
    }

    @BatchMapping(typeName = "Product", maxBatchSize = MAX_BATCH_SIZE)
    public Map<Product, List<Product>> related(List<Product> products) {
        return batch(products, Product::id, catalog::relatedByProductIds, List.of());
    }

    @BatchMapping(typeName = "Category", maxBatchSize = MAX_BATCH_SIZE)
    public Map<Category, Category> parent(List<Category> categories) {
        return batch(categories, Category::parentId, catalog::categoriesByIds, null);
    }

    @BatchMapping(typeName = "Category", maxBatchSize = MAX_BATCH_SIZE)
    public Map<Category, List<Category>> children(List<Category> categories) {
        return batch(categories, Category::id, catalog::childrenByParentIds, List.of());
    }

    @BatchMapping(typeName = "Category", field = "products", maxBatchSize = MAX_BATCH_SIZE)
    public Map<Category, List<Product>> categoryProducts(List<Category> categories) {
        return batch(categories, Category::id, catalog::productsByCategoryIds, List.of());
    }

    @BatchMapping(typeName = "Brand", field = "products", maxBatchSize = MAX_BATCH_SIZE)
    public Map<Brand, List<Product>> brandProducts(List<Brand> brands) {
        return batch(brands, Brand::id, catalog::productsByBrandIds, List.of());
    }

    private static <S, R> Map<S, R> batch(
            List<S> sources, Function<S, String> keyOf, Function<Collection<String>, Map<String, R>> load, R missing) {

        List<String> keys = sources.stream().map(keyOf).filter(Objects::nonNull).distinct().toList();
        Map<String, R> loaded = load.apply(keys);
        Map<S, R> result = new HashMap<>();
        for (S source : sources) {
            String key = keyOf.apply(source);
            R value = key == null ? missing : loaded.getOrDefault(key, missing);
            if (value != null) {
                result.put(source, value);
            }
        }
        return result;
    }
}

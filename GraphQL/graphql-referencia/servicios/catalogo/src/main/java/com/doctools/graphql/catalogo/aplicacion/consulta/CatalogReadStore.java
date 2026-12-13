package com.doctools.graphql.catalogo.aplicacion.consulta;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.doctools.graphql.catalogo.dominio.Brand;
import com.doctools.graphql.catalogo.dominio.CatalogNode;
import com.doctools.graphql.catalogo.dominio.Category;
import com.doctools.graphql.catalogo.dominio.Product;

/** Puerto de lectura del catálogo. Sus métodos por colección evitan N+1. */
public interface CatalogReadStore {

    Optional<Product> productById(String id);

    Optional<Product> productBySku(String sku);

    Map<String, Product> productsByIds(Collection<String> ids);

    Map<String, Category> categoriesByIds(Collection<String> ids);

    Map<String, Brand> brandsByIds(Collection<String> ids);

    List<Category> categoriesUnder(String parentId);

    Map<String, List<Category>> childrenByParentIds(Collection<String> ids);

    Map<String, List<Product>> productsByCategoryIds(Collection<String> ids);

    Map<String, List<Product>> productsByBrandIds(Collection<String> ids);

    Map<String, List<Product>> relatedByProductIds(Collection<String> ids);

    List<CatalogNode> search(String text, int first);

    List<Product> products(ProductQuery.Filter filter, ProductQuery.Order order, ProductQuery.Position after, int limit);

    long count(ProductQuery.Filter filter);
}

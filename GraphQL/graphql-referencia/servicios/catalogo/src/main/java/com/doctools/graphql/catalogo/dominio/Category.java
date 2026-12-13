package com.doctools.graphql.catalogo.dominio;

/** Nodo jerárquico. Solo las categorías raíz tienen una clave de padre nula. */
public record Category(String id, String name, String description, String parentId) implements CatalogNode {
}

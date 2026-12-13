package com.doctools.graphql.catalogo.dominio;

/** Contrato de identidad compartida para recorrer entidades heterogéneas. */
public sealed interface CatalogNode permits Product, Category, Brand {
    String id();
    String name();
}

package com.doctools.graphql.catalogo.dominio;

import java.net.URL;

/** Marca de un fabricante con sitio web opcional. */
public record Brand(String id, String name, URL website) implements CatalogNode {
}

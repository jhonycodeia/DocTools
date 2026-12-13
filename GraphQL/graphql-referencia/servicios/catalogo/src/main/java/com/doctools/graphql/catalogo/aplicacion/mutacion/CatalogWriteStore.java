package com.doctools.graphql.catalogo.aplicacion.mutacion;

import com.doctools.graphql.catalogo.dominio.Product;

/** Puerto de persistencia de escrituras y control optimista de concurrencia. */
public interface CatalogWriteStore {

    void insert(Product product);

    /** Devuelve false si cambió la versión entre la lectura y el intento de escritura. */
    boolean update(Product product, long expectedVersion);
}

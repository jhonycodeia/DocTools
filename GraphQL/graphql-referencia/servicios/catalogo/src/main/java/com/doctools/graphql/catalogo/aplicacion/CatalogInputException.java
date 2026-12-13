package com.doctools.graphql.catalogo.aplicacion;

/** Rechazo de entrada con mensaje seguro para el contrato público del catálogo. */
public class CatalogInputException extends IllegalArgumentException {

    public CatalogInputException(String message) {
        super(message);
    }

    public CatalogInputException(String message, Throwable cause) {
        super(message, cause);
    }
}

package com.doctools.ejercicios.catalogo.adaptador.graphql;

import graphql.schema.DataFetcher;
import graphql.schema.GraphQLFieldDefinition;
import graphql.schema.idl.SchemaDirectiveWiring;
import graphql.schema.idl.SchemaDirectiveWiringEnvironment;
import java.util.Locale;

/** Envuelve el resolver ya registrado para alterar la salida del campo anotado. */
public class DirectivaMayusculas implements SchemaDirectiveWiring {
    @Override
    public GraphQLFieldDefinition onField(SchemaDirectiveWiringEnvironment<GraphQLFieldDefinition> entorno) {
        DataFetcher<?> anterior = entorno.getFieldDataFetcher();
        entorno.setFieldDataFetcher(peticion -> {
            Object resultado = anterior.get(peticion);
            return resultado instanceof String texto ? texto.toUpperCase(Locale.ROOT) : resultado;
        });
        return entorno.getElement();
    }
}

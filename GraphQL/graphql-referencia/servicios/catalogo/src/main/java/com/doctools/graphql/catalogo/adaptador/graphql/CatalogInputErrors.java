package com.doctools.graphql.catalogo.adaptador.graphql;

import java.util.Map;

import com.doctools.graphql.catalogo.aplicacion.CatalogInputException;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;

import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.web.bind.annotation.ControllerAdvice;

/** Traduce las validaciones de catálogo posteriores a la coerción sin exponer excepciones internas. */
@ControllerAdvice
public class CatalogInputErrors {

    @GraphQlExceptionHandler
    public GraphQLError invalidInput(CatalogInputException exception, DataFetchingEnvironment environment) {
        return GraphqlErrorBuilder.newError(environment)
                .errorType(ErrorType.BAD_REQUEST)
                .message(exception.getMessage())
                .extensions(Map.of("code", "ENTRADA_INVALIDA"))
                .build();
    }
}

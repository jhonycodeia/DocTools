package com.doctools.graphql.plataforma.adaptador.graphql;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import jakarta.validation.ConstraintViolationException;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;

import java.util.List;
import java.util.Map;

/** Da a los errores esperados un código estable y evita exponer valores rechazados. */
public final class ErroresGraphQl extends DataFetcherExceptionResolverAdapter {

    @Override
    protected GraphQLError resolveToSingleError(Throwable error, DataFetchingEnvironment campo) {
        return switch (error) {
            case ConstraintViolationException invalidos -> entradaInvalida(campo,
                    invalidos.getConstraintViolations().stream()
                            .map(violacion -> violacion.getPropertyPath().toString())
                            .distinct().sorted().toList());
            case BindException enlace -> entradaInvalida(campo,
                    enlace.getFieldErrors().stream().map(org.springframework.validation.FieldError::getField)
                            .distinct().sorted().toList());
            case AuthenticationException sinSesion -> GraphqlErrorBuilder.newError(campo)
                    .errorType(ErrorType.UNAUTHORIZED).message("Se requiere autenticación.").build();
            case AccessDeniedException sinPermiso -> GraphqlErrorBuilder.newError(campo)
                    .errorType(ErrorType.FORBIDDEN).message("El usuario no tiene permiso para este campo.").build();
            default -> null;
        };
    }

    private GraphQLError entradaInvalida(DataFetchingEnvironment campo, List<String> campos) {
        return GraphqlErrorBuilder.newError(campo)
                .errorType(ErrorType.BAD_REQUEST).message("Revise los argumentos de la operación.")
                .extensions(Map.of("code", "ENTRADA_INVALIDA", "campos", campos))
                .build();
    }
}

package com.doctools.ejercicios.catalogo.adaptador.graphql;

import com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import jakarta.validation.ConstraintViolationException;
import java.util.Map;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

/** Expone errores esperados con códigos consumibles. Spring registra los fallos imprevistos. */
@Component
public class ErroresGraphQl extends DataFetcherExceptionResolverAdapter {
    public ErroresGraphQl() {
        setThreadLocalContextAware(true);
    }

    @Override
    protected GraphQLError resolveToSingleError(Throwable error, DataFetchingEnvironment entorno) {
        return switch (error) {
            case FalloCatalogo fallo -> respuesta(entorno, tipo(fallo), fallo.codigo().name(), fallo.getMessage());
            case AccessDeniedException ignorado -> respuesta(entorno, ErrorType.FORBIDDEN,
                    "SIN_PERMISO", "Necesitas el rol ADMIN");
            case org.springframework.security.core.AuthenticationException ignorado ->
                    respuesta(entorno, ErrorType.UNAUTHORIZED, "SIN_AUTENTICACION", "Inicia sesión como administrador");
            case ConstraintViolationException ignorado -> entradaInvalida(entorno);
            case HandlerMethodValidationException ignorado -> entradaInvalida(entorno);
            case BindException ignorado -> entradaInvalida(entorno);
            default -> null;
        };
    }

    private ErrorType tipo(FalloCatalogo fallo) {
        return switch (fallo.codigo()) {
            case ENTRADA_INVALIDA, CONFLICTO -> ErrorType.BAD_REQUEST;
            case NO_ENCONTRADO -> ErrorType.NOT_FOUND;
            case DEPENDENCIA_NO_DISPONIBLE -> ErrorType.INTERNAL_ERROR;
        };
    }

    private GraphQLError entradaInvalida(DataFetchingEnvironment entorno) {
        return respuesta(entorno, ErrorType.BAD_REQUEST, "ENTRADA_INVALIDA", "Revisa los datos de entrada");
    }

    private GraphQLError respuesta(DataFetchingEnvironment entorno, ErrorType tipo, String codigo, String mensaje) {
        return GraphqlErrorBuilder.newError(entorno).errorType(tipo).message(mensaje)
                .extensions(Map.of("codigo", codigo)).build();
    }
}

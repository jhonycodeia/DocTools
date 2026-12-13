package com.doctools.graphql.plataforma.adaptador.graphql;

import com.doctools.graphql.plataforma.aplicacion.documentos.DocumentosPersistidos;
import com.doctools.graphql.plataforma.aplicacion.puerto.LimitePeticiones;

import graphql.ExecutionResult;
import graphql.GraphqlErrorBuilder;
import org.springframework.dao.DataAccessException;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.graphql.support.DefaultExecutionGraphQlResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import reactor.core.publisher.Mono;

import java.util.Map;

/** Controla una ventana por usuario, resuelve APQ y deja a GraphQL seleccionar y ejecutar la operación. */
public final class InterceptorOperacionGraphQl implements WebGraphQlInterceptor {
    private final DocumentosPersistidos documentos;
    private final LimitePeticiones limite;

    public InterceptorOperacionGraphQl(DocumentosPersistidos documentos, LimitePeticiones limite) {
        this.documentos = documentos;
        this.limite = limite;
    }

    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        var usuario = SecurityContextHolder.getContext().getAuthentication();
        if (usuario == null || !usuario.isAuthenticated() || usuario instanceof AnonymousAuthenticationToken) {
            return rechazo(request, ErrorType.UNAUTHORIZED, "UNAUTHENTICATED", "Se requiere autenticación.");
        }
        try {
            if (!limite.admitir(usuario.getName())) {
                return rechazo(request, ErrorType.FORBIDDEN, "RATE_LIMITED",
                        "Se alcanzó el límite de operaciones por minuto.");
            }
        } catch (DataAccessException error) {
            return rechazo(request, ErrorType.INTERNAL_ERROR, "RATE_LIMIT_UNAVAILABLE",
                    "El control de frecuencia no está disponible.");
        }

        DocumentosPersistidos.Documento documento;
        try {
            documento = documentos.resolver(request.getDocument(), request.getExtensions());
        } catch (DocumentosPersistidos.SolicitudRechazada error) {
            return rechazo(request, ErrorType.BAD_REQUEST, error.codigo(), error.getMessage());
        }
        request.configureExecutionInput((input, builder) -> builder.query(documento.texto()).build());
        return chain.next(request).doOnNext(respuesta -> {
            if (respuesta.getExecutionResult().isDataPresent()) {
                documentos.registrar(documento);
            }
        });
    }

    private Mono<WebGraphQlResponse> rechazo(WebGraphQlRequest request, ErrorType tipo, String codigo, String mensaje) {
        var error = GraphqlErrorBuilder.newError().errorType(tipo).message(mensaje)
                .extensions(Map.of("code", codigo)).build();
        var resultado = ExecutionResult.newExecutionResult().addError(error).build();
        return Mono.just(new WebGraphQlResponse(new DefaultExecutionGraphQlResponse(request.toExecutionInput(),
                resultado)));
    }
}

package com.doctools.ejercicios.catalogo.adaptador.graphql;

import java.util.UUID;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Copia un identificador validado al contexto de ejecución y a la respuesta HTTP. */
@Component
public class ContextoPeticion implements WebGraphQlInterceptor {
    private static final String CABECERA = "X-Correlacion";

    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest peticion, Chain cadena) {
        String recibido = peticion.getHeaders().getFirst(CABECERA);
        String id = recibido != null && recibido.matches("[a-zA-Z0-9_-]{1,64}")
                ? recibido : UUID.randomUUID().toString();
        peticion.configureExecutionInput((entrada, builder) -> builder
                .graphQLContext(contexto -> contexto.put("correlacion", id)).build());
        return cadena.next(peticion).doOnNext(respuesta -> respuesta.getResponseHeaders().set(CABECERA, id));
    }
}

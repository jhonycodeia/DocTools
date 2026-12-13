package com.doctools.graphql.plataforma.infraestructura.configuracion;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Límites ajustables por servicio. Las ventanas de frecuencia duran un minuto. */
@Validated
@ConfigurationProperties("referencia.graphql")
public record PoliticaGraphQl(
        @DefaultValue("12") @Positive int profundidadMaxima,
        @DefaultValue("400") @Positive @Max(10000) int complejidadMaxima,
        @DefaultValue("120") @Positive @Max(1000000) int peticionesPorMinuto,
        @DefaultValue("65536") @Positive @Max(1048576) int bytesMaximosHttp,
        @DefaultValue("false") boolean soloDocumentosConfiables,
        @DefaultValue("classpath*:trusted/*.graphql") String documentosConfiables) {
}

package com.doctools.ejercicios.resenas.infraestructura;

import com.doctools.ejercicios.resenas.aplicacion.ConsultarResenas;
import com.doctools.ejercicios.resenas.aplicacion.LecturaResenas;
import org.springframework.boot.graphql.autoconfigure.GraphQlSourceBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.data.federation.FederationSchemaFactory;

/** Aplica Federation al SDL y ensambla las dependencias de Reseñas. */
@Configuration(proxyBeanMethods = false)
class ConfiguracionResenas {
    @Bean
    FederationSchemaFactory federationSchemaFactory() {
        return new FederationSchemaFactory();
    }

    @Bean
    GraphQlSourceBuilderCustomizer subgrafo(FederationSchemaFactory federation) {
        return builder -> builder.schemaFactory(federation::createGraphQLSchema);
    }

    @Bean
    ConsultarResenas consultarResenas(LecturaResenas lectura) {
        return new ConsultarResenas(lectura);
    }
}

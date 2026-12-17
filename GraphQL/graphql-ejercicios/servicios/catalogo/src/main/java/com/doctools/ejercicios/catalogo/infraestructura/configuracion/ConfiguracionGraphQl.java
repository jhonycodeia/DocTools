package com.doctools.ejercicios.catalogo.infraestructura.configuracion;

import com.doctools.ejercicios.catalogo.adaptador.graphql.CacheApq;
import com.doctools.ejercicios.catalogo.adaptador.graphql.DirectivaMayusculas;
import com.doctools.ejercicios.catalogo.adaptador.graphql.EscalarFecha;
import com.doctools.ejercicios.catalogo.dominio.Autor;
import com.doctools.ejercicios.catalogo.dominio.Libro;
import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.MaxQueryDepthInstrumentation;
import graphql.execution.preparsed.persisted.ApolloPersistedQuerySupport;
import graphql.schema.TypeResolver;
import graphql.schema.idl.TypeRuntimeWiring;
import org.springframework.boot.graphql.autoconfigure.GraphQlSourceBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.data.federation.FederationSchemaFactory;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

/** Conecta los puntos de extensión de Spring y GraphQL Java. */
@Configuration(proxyBeanMethods = false)
class ConfiguracionGraphQl {
    @Bean
    FederationSchemaFactory federationSchemaFactory() {
        return new FederationSchemaFactory();
    }

    @Bean
    GraphQlSourceBuilderCustomizer subgrafo(FederationSchemaFactory federation) {
        return builder -> builder.schemaFactory(federation::createGraphQLSchema)
                .configureGraphQl(graphql -> graphql.preparsedDocumentProvider(new ApolloPersistedQuerySupport(new CacheApq())));
    }

    @Bean
    RuntimeWiringConfigurer cableado() {
        TypeResolver concreto = entorno -> switch (entorno.getObject()) {
            case Libro ignorado -> entorno.getSchema().getObjectType("Libro");
            case Autor ignorado -> entorno.getSchema().getObjectType("Autor");
            default -> null;
        };
        return wiring -> wiring.scalar(EscalarFecha.construir())
                .directive("mayusculas", new DirectivaMayusculas())
                .type(TypeRuntimeWiring.newTypeWiring("Query")
                        .dataFetcher("versionApi", entorno -> "1.0"))
                .type(TypeRuntimeWiring.newTypeWiring("Nodo").typeResolver(concreto))
                .type(TypeRuntimeWiring.newTypeWiring("ResultadoBusqueda").typeResolver(concreto));
    }

    @Bean
    MaxQueryDepthInstrumentation limiteDeProfundidad() {
        return new MaxQueryDepthInstrumentation(12);
    }

    @Bean
    MaxQueryComplexityInstrumentation limiteDeComplejidad() {
        // La conexión multiplica el costo de sus selecciones por la cantidad solicitada.
        return new MaxQueryComplexityInstrumentation(180, (campo, hijos) -> {
            int filas = campo.getArguments().get("first") instanceof Integer first
                    ? Math.clamp(first, 1, 20) : 1;
            return 1 + filas * hijos;
        });
    }
}

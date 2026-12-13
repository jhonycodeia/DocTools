package com.doctools.graphql.plataforma.adaptador.configuracion;

import com.doctools.graphql.plataforma.adaptador.graphql.CacheDocumentosGraphQl;
import com.doctools.graphql.plataforma.adaptador.graphql.ErroresGraphQl;
import com.doctools.graphql.plataforma.adaptador.graphql.InterceptorOperacionGraphQl;
import com.doctools.graphql.plataforma.aplicacion.documentos.DocumentosPersistidos;
import com.doctools.graphql.plataforma.aplicacion.puerto.LimitePeticiones;
import com.doctools.graphql.plataforma.aplicacion.puerto.DocumentosAprendidos;
import com.doctools.graphql.plataforma.infraestructura.cache.AlmacenamientoGraphQl;
import com.doctools.graphql.plataforma.infraestructura.configuracion.CatalogoDocumentosConfiables;
import com.doctools.graphql.plataforma.infraestructura.configuracion.PoliticaGraphQl;
import com.doctools.graphql.plataforma.infraestructura.seguridad.SeguridadGraphQl;
import com.doctools.graphql.plataforma.infraestructura.limite.LimitesPeticionesConfiguration;

import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.MaxQueryDepthInstrumentation;
import graphql.scalars.ExtendedScalars;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.graphql.autoconfigure.GraphQlSourceBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.graphql.data.federation.FederationSchemaFactory;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

import java.io.IOException;

/** Punto de entrada para importar los componentes comunes desde un subgrafo. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PoliticaGraphQl.class)
@Import({SeguridadGraphQl.class, AlmacenamientoGraphQl.class, LimitesPeticionesConfiguration.class})
public class PlataformaGraphQlConfiguration {

    /** Agrega los campos y tipos reservados de Federation y conecta @EntityMapping. */
    @Bean
    FederationSchemaFactory federationSchemaFactory() {
        return new FederationSchemaFactory();
    }

    /** Configura la generación del subgrafo y la caché de parseo/validación del SDL. */
    @Bean
    GraphQlSourceBuilderCustomizer federationYCacheDeDocumentos(FederationSchemaFactory factory) {
        return builder -> builder.schemaFactory(factory::createGraphQLSchema)
                .configureGraphQl(graphQL -> graphQL.preparsedDocumentProvider(new CacheDocumentosGraphQl()));
    }

    /** Los escalares tienen un contrato de conversión tanto en variables como en literales. */
    @Bean
    RuntimeWiringConfigurer escalaresGraphQl() {
        return wiring -> wiring.scalar(ExtendedScalars.DateTime)
                .scalar(ExtendedScalars.Date)
                .scalar(ExtendedScalars.GraphQLBigDecimal)
                .scalar(ExtendedScalars.GraphQLBigDecimal.transform(scalar -> scalar.name("Decimal")))
                .scalar(ExtendedScalars.GraphQLLong)
                .scalar(ExtendedScalars.Json)
                .scalar(ExtendedScalars.UUID)
                .scalar(ExtendedScalars.Url.transform(scalar -> scalar.name("URL")));
    }

    /** Evalúa la profundidad de la selección antes de ejecutar resolvers. */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    MaxQueryDepthInstrumentation limiteProfundidad(PoliticaGraphQl politica) {
        return new MaxQueryDepthInstrumentation(politica.profundidadMaxima());
    }

    /** Pondera los hijos por el tamaño solicitado en first, limit o pageSize. */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE + 1)
    MaxQueryComplexityInstrumentation limiteComplejidad(PoliticaGraphQl politica) {
        return new MaxQueryComplexityInstrumentation(politica.complejidadMaxima(), (campo, hijos) -> {
            int multiplicador = campo.getArguments().entrySet().stream()
                    .filter(argumento -> switch (argumento.getKey()) {
                        case "first", "last", "limit", "pageSize", "size" -> true;
                        default -> false;
                    })
                    .map(java.util.Map.Entry::getValue)
                    .filter(Number.class::isInstance)
                    .map(Number.class::cast)
                    .mapToInt(Number::intValue)
                    .map(valor -> Math.clamp(valor, 1, 100))
                    .max().orElse(1);
            return (int) Math.min(1L + (long) hijos * multiplicador, politica.complejidadMaxima() + 1L);
        });
    }

    /** El catálogo de documentos confiables se carga al iniciar el subgrafo. */
    @Bean
    DocumentosPersistidos documentosPersistidos(PoliticaGraphQl politica, ResourcePatternResolver recursos,
                                                 DocumentosAprendidos aprendidos) throws IOException {
        return CatalogoDocumentosConfiables.cargar(politica, recursos, aprendidos);
    }

    /** Aplica límites de frecuencia y prepara documentos persistidos para los transportes Spring. */
    @Bean
    InterceptorOperacionGraphQl interceptorOperacionGraphQl(DocumentosPersistidos documentos,
                                                            LimitePeticiones limite) {
        return new InterceptorOperacionGraphQl(documentos, limite);
    }

    /** Traduce errores esperados de validación y autorización a la respuesta GraphQL. */
    @Bean
    ErroresGraphQl erroresGraphQl() {
        return new ErroresGraphQl();
    }
}

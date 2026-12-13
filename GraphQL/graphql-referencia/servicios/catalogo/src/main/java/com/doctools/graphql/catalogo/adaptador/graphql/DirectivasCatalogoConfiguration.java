package com.doctools.graphql.catalogo.adaptador.graphql;

import java.util.Locale;

import graphql.schema.DataFetcherFactories;
import graphql.schema.GraphQLFieldDefinition;
import graphql.schema.PropertyDataFetcher;
import graphql.schema.idl.SchemaDirectiveWiring;
import graphql.schema.idl.SchemaDirectiveWiringEnvironment;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

/** Cablea una directiva SDL que transforma el resultado del resolver y conserva su modo asíncrono. */
@Configuration(proxyBeanMethods = false)
public class DirectivasCatalogoConfiguration {

    @Bean
    RuntimeWiringConfigurer uppercaseDirective() {
        return builder -> builder.directive("uppercase", new SchemaDirectiveWiring() {
            @Override
            public GraphQLFieldDefinition onField(SchemaDirectiveWiringEnvironment<GraphQLFieldDefinition> environment) {
                String property = environment.getAppliedDirective().getArgument("source").getValue();
                environment.setFieldDataFetcher(DataFetcherFactories.wrapDataFetcher(
                        PropertyDataFetcher.fetching(property),
                        (fetch, value) -> value instanceof String text ? text.toUpperCase(Locale.ROOT) : value));
                return environment.getElement();
            }
        });
    }
}

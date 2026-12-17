package com.doctools.ejercicios.catalogo;

import graphql.ExecutionInput;
import graphql.GraphQL;
import graphql.incremental.IncrementalExecutionResult;
import graphql.schema.idl.RuntimeWiring;
import graphql.schema.idl.SchemaGenerator;
import graphql.schema.idl.SchemaParser;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;

import static org.assertj.core.api.Assertions.assertThat;

/** Ejercicio de @defer en el motor sin depender de un protocolo HTTP experimental. */
class EntregaIncrementalTest {
    @Test
    void entregaPrimeroElTituloYLuegoLaSinopsis() {
        var tipos = new SchemaParser().parse("""
                type Query { ficha: Ficha }
                type Ficha { titulo: String!, sinopsis: String! }
                """);
        var resolvers = RuntimeWiring.newRuntimeWiring().type("Query", tipo -> tipo.dataFetcher("ficha",
                entorno -> Map.of("titulo", "GraphQL práctico", "sinopsis", "Contratos y resolvers"))).build();
        var esquema = new SchemaGenerator().makeExecutableSchema(tipos, resolvers);
        GraphQL motor = GraphQL.newGraphQL(esquema).build();

        var entrada = ExecutionInput.newExecutionInput().query("""
                { ficha { titulo ... @defer(label:"detalle") { sinopsis } } }
                """);
        GraphQL.unusualConfiguration(entrada).incrementalSupport().enableIncrementalSupport(true);
        var respuesta = motor.execute(entrada.build());
        assertThat(respuesta.getErrors()).isEmpty();
        assertThat(respuesta).isInstanceOf(IncrementalExecutionResult.class);
        var incremental = (IncrementalExecutionResult) respuesta;
        assertThat(incremental.toSpecification().get("data")).isEqualTo(Map.of("ficha", Map.of("titulo", "GraphQL práctico")));
        assertThat(incremental.hasNext()).isTrue();

        var segundo = Flux.from(incremental.getIncrementalItemPublisher()).blockLast(Duration.ofSeconds(3));
        assertThat(segundo).isNotNull();
        assertThat(segundo.hasNext()).isFalse();
        assertThat(segundo.toSpecification().toString()).contains("detalle", "sinopsis", "Contratos y resolvers");
    }
}

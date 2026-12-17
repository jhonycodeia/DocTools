package com.doctools.ejercicios.catalogo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.GraphQlTester;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

/** Prueba el contrato SDL y los adaptadores sin abrir puertos ni instalar PostgreSQL. */
@SpringBootTest
@AutoConfigureGraphQlTester
class AplicacionCatalogoTest {
    @Autowired
    GraphQlTester api;

    @Test
    void seleccionaAliasFragmentosYDirectivas() {
        api.document("""
                query Lectura($id: ID!, $detalle: Boolean!) {
                  elegido: libro(por: {id: $id}) {
                    ...Basico
                    sinopsis @include(if: $detalle)
                    autor { nombre }
                  }
                }
                fragment Basico on Libro { titulo tituloDestacado publicado }
                """).variable("id", "l-01").variable("detalle", false).execute()
                .path("elegido.titulo").entity(String.class).isEqualTo("GraphQL práctico")
                .path("elegido.tituloDestacado").entity(String.class).isEqualTo("GRAPHQL PRÁCTICO")
                .path("elegido.publicado").entity(String.class).isEqualTo("2025-04-03")
                .path("elegido.autor.nombre").entity(String.class).isEqualTo("Ada Salas")
                .path("elegido.sinopsis").pathDoesNotExist();
    }

    @Test
    void rechazaDosClavesEnOneOf() {
        api.document("{ libro(por:{id:\"l-01\",isbn:\"9780000000001\"}) { id } }")
                .execute().errors().satisfy(errores -> assertThat(errores).hasSize(1));
    }

    @Test
    void resuelveInterfaceUnionYLoteExplicito() {
        api.document("""
                {
                  nodo(id:"a-01") { id ... on Autor { nombre } }
                  buscarResultado(id:"l-01") { __typename ... on Libro { titulo } }
                  libros { nodes { autorAlternativo { nombre } } }
                }
                """).execute()
                .path("nodo.nombre").entity(String.class).isEqualTo("Ada Salas")
                .path("buscarResultado.__typename").entity(String.class).isEqualTo("Libro")
                .path("libros.nodes[2].autorAlternativo.nombre").entity(String.class).isEqualTo("Ada Salas");
    }

    @Test
    void aíslaElContextoDeCadaRama() {
        api.document("""
                {
                  normal: libro(por:{id:"l-01"}) { origen }
                  detalle: vistaLibro(id:"l-01") { origen }
                }
                """).execute()
                .path("normal.origen").entity(String.class).isEqualTo("catalogo")
                .path("detalle.origen").entity(String.class).isEqualTo("vista-detallada");
    }

    @Test
    void conservaElOrdenAlUsarCursor() {
        String cursor = api.document("{libros(first:1){pageInfo{endCursor hasNextPage}}}")
                .execute().path("libros.pageInfo.endCursor").entity(String.class).get();
        api.document("query Pagina($cursor:String){libros(first:1,after:$cursor){nodes{id}}}")
                .variable("cursor", cursor).execute()
                .path("libros.nodes[0].id").entity(String.class).isEqualTo("l-02");
    }

    @Test
    void listaEntidadesFederadas() {
        api.document("""
                { _entities(representations:[{__typename:"Libro",id:"l-01"}]) {
                    ... on Libro { titulo }
                } }
                """).execute().path("_entities[0].titulo").entity(String.class).isEqualTo("GraphQL práctico");
    }

    @Test
    void publicaPulsosYCompletaElFlujo() {
        var pulsos = api.document("subscription { pulso(cantidad: 2) }")
                .executeSubscription().toFlux("pulso", Integer.class);
        StepVerifier.create(pulsos).expectNext(1, 2).verifyComplete();
    }
}

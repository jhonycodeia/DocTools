package com.doctools.ejercicios.resenas;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.GraphQlTester;

@SpringBootTest
@AutoConfigureGraphQlTester
class AplicacionResenasTest {
    @Autowired
    GraphQlTester api;

    @Test
    void resuelveRepresentacionesEnBloque() {
        api.document("""
                { _entities(representations:[
                    {__typename:"Libro",id:"l-01"},{__typename:"Libro",id:"l-02"}]) {
                    ... on Libro { id resenas { estrellas } }
                } }
                """).execute()
                .path("_entities[0].resenas[*].estrellas").entityList(Integer.class).containsExactly(5, 4)
                .path("_entities[1].resenas").entityList(Object.class).hasSize(0);
    }

    @Test
    void conoceLaReferenciaAunqueElLibroSeaDeOtroServicio() {
        api.document("{ resena(id:\"r-01\") { libro { id } } }")
                .execute().path("resena.libro.id").entity(String.class).isEqualTo("l-01");
    }
}

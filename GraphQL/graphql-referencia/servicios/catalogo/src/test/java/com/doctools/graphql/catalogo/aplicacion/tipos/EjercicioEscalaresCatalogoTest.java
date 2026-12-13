package com.doctools.graphql.catalogo.aplicacion.tipos;

import java.util.Arrays;
import java.util.List;

import com.doctools.graphql.catalogo.aplicacion.tipos.EjercicioEscalaresCatalogo.ScalarValues;
import com.doctools.graphql.catalogo.dominio.ProductStatus;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Prueba que las listas puedan contener null y que la salida obligatoria siempre se materialice. */
class EjercicioEscalaresCatalogoTest {

    @Test
    void respetaPosicionesNulasYSupleLaListaObligatoriaSinElementos() {
        ScalarValues inputs = new ScalarValues("id", "Saludo", 42, 4.25, true, null, null,
                null, null, null, null, null, null, ProductStatus.ACTIVE, null, Arrays.asList("uno", null),
                null, List.of(List.of(1), List.of(2, 3)));

        var result = new EjercicioEscalaresCatalogo().describe(inputs);

        assertThat(result.requiredList()).containsExactly("uno", null);
        assertThat(result.optionalList()).isNull();
        assertThat(result.requiredListOfRequiredItems()).isEmpty();
        assertThat(result.matrix()).containsExactly(List.of(1), List.of(2, 3));
    }
}

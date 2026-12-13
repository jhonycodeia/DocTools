package com.doctools.graphql.catalogo.aplicacion.consulta;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.doctools.graphql.catalogo.dominio.Product;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.doctools.graphql.catalogo.CatalogFixtures.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Pruebas de navegación, orden, cursores y límites sin base de datos. */
@ExtendWith(MockitoExtension.class)
class EjercicioConsultaCatalogoTest {

    @Mock
    CatalogReadStore store;

    EjercicioConsultaCatalogo exercise;

    @BeforeEach
    void preparar() {
        exercise = new EjercicioConsultaCatalogo(store);
    }

    @Test
    void conservaElOrdenYContinuaDesdeElCursorDelUltimoBorde() {
        Product first = product("p-first", "200", 4, 0);
        Product second = product("p-second", "200", 3, 0);
        ProductQuery.Filter filter = ProductQuery.Filter.NONE;
        ProductQuery.Order order = ProductQuery.Order.PRICE_DESC;
        when(store.products(filter, order, null, 2)).thenReturn(List.of(first, second));
        when(store.products(filter, order, new ProductQuery.Position("p-first", "200"), 2))
                .thenReturn(List.of(second));
        when(store.count(filter)).thenReturn(2L);

        ProductQuery.Connection page = exercise.page(filter, order, new ProductQuery.Page(1, null));
        assertThat(page.edges()).singleElement().extracting(ProductQuery.Edge::node).isEqualTo(first);
        assertThat(page.pageInfo().hasNextPage()).isTrue();
        assertThat(page.pageInfo().hasPreviousPage()).isFalse();
        assertThat(page.totalCount()).isEqualTo(2);

        ProductQuery.Connection next = exercise.page(filter, order, new ProductQuery.Page(1, page.pageInfo().endCursor()));
        assertThat(next.edges()).singleElement().extracting(ProductQuery.Edge::node).isEqualTo(second);
        assertThat(next.pageInfo().hasNextPage()).isFalse();
        assertThat(next.pageInfo().hasPreviousPage()).isTrue();
    }

    @Test
    void rechazaUnCursorDeOtroOrdenYUnRangoDePreciosInvertido() {
        String cursor = ProductCursor.encode(ProductQuery.Order.NAME_ASC, product("p-first", "200", 4, 0));
        ProductQuery.Filter invalidRange = new ProductQuery.Filter(
                null, null, null, null, BigDecimal.TEN, BigDecimal.ONE, null, null);

        assertThatThrownBy(() -> exercise.page(
                ProductQuery.Filter.NONE, ProductQuery.Order.PRICE_ASC, new ProductQuery.Page(1, cursor)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Cursor inválido");
        assertThatThrownBy(() -> exercise.page(
                invalidRange, ProductQuery.Order.PRICE_ASC, new ProductQuery.Page(1, null)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("minimumPrice");
        verifyNoInteractions(store);
    }

    @Test
    void usaUnTipoConcretoParaIdsConocidosYDevuelveNullParaTiposDesconocidos() {
        Product ref = product("p-first", "200", 4, 0);
        when(store.productById(ref.id())).thenReturn(Optional.of(ref));

        assertThat(exercise.node(ref.id())).isSameAs(ref);
        assertThat(exercise.node("x-clave-desconocida")).isNull();
    }
}

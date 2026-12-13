package com.doctools.graphql.catalogo.aplicacion.mutacion;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.doctools.graphql.catalogo.aplicacion.consulta.CatalogReadStore;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.Adjust;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.CatalogProblem;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.CatalogProblemCode;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.Create;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.Patch;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.ProductUpdated;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.StockAdjusted;
import com.doctools.graphql.catalogo.dominio.Category;
import com.doctools.graphql.catalogo.dominio.Product;
import com.doctools.graphql.catalogo.dominio.ProductStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static com.doctools.graphql.catalogo.CatalogFixtures.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Prueba escrituras, resultados tipados, omisión de propiedades y conflictos de versión. */
@ExtendWith(MockitoExtension.class)
class EjercicioMutacionesCatalogoTest {

    @Mock
    CatalogReadStore reads;

    @Mock
    CatalogWriteStore writes;

    @Mock
    ApplicationEventPublisher events;

    EjercicioMutacionesCatalogo exercise;

    @BeforeEach
    void preparar() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T08:00:00Z"), ZoneOffset.UTC);
        exercise = new EjercicioMutacionesCatalogo(reads, writes, events, clock);
    }

    @Test
    void conservaDescripcionOmitidaYEliminaDescripcionExplicita() {
        Product original = product("p-test", "200", 5, 0);
        when(reads.productById(original.id())).thenReturn(Optional.of(original));
        when(writes.update(any(), eq(0L))).thenReturn(true);

        var kept = exercise.patch(original.id(), 0, new Patch("Nombre nuevo", false, null, null, null));
        var removed = exercise.patch(original.id(), 0, new Patch(null, true, null, null, null));

        assertThat(kept.product().description()).isEqualTo(original.description());
        assertThat(kept.product().version()).isEqualTo(1);
        assertThat(removed.product().description()).isNull();
    }

    @Test
    void detectaLaCarreraEntreLaLecturaYLaActualizacion() {
        Product original = product("p-test", "200", 5, 0);
        Product changed = product("p-test", "200", 4, 1);
        when(reads.productById(original.id())).thenReturn(Optional.of(original), Optional.of(changed));
        when(writes.update(any(), eq(0L))).thenReturn(false);

        var result = exercise.adjust(new Adjust(original.id(), 0, -1));

        assertThat(result).isInstanceOfSatisfying(CatalogProblem.class, problem -> {
            assertThat(problem.code()).isEqualTo(CatalogProblemCode.VERSION_CONFLICT);
            assertThat(problem.currentVersion()).isEqualTo(1L);
        });
        verifyNoInteractions(events);
    }

    @Test
    void publicaUnaInvalidacionSoloAlGuardarElAjuste() {
        Product original = product("p-test", "200", 5, 0);
        when(reads.productById(original.id())).thenReturn(Optional.of(original));
        when(writes.update(any(), eq(0L))).thenReturn(true);

        assertThat(exercise.adjust(new Adjust(original.id(), 0, -2)))
                .isInstanceOfSatisfying(StockAdjusted.class, adjusted -> {
                    assertThat(adjusted.previousStock()).isEqualTo(5);
                    assertThat(adjusted.currentStock()).isEqualTo(3);
                    assertThat(adjusted.product().version()).isEqualTo(1L);
                });
        verify(events).publishEvent(new ProductUpdated(original.id()));
    }

    @Test
    void rechazaElLoteCompletoSiElMismoSkuSeRepite() {
        Product seed = product("p-test", "200", 5, 0);
        String categoryId = seed.categoryId();
        Category category = new Category(categoryId, "Periféricos", null, null);
        when(reads.productBySku("REPETIDO")).thenReturn(Optional.empty());
        when(reads.categoriesByIds(List.of(categoryId))).thenReturn(Map.of(categoryId, category));

        var first = new Create("repetido", "Equipo 1", null, categoryId, null, seed.price(),
                "BOG-01", 1, 100, ProductStatus.DRAFT);
        var second = new Create("REPETIDO", "Equipo 2", null, categoryId, null, seed.price(),
                "BOG-01", 1, 200, ProductStatus.DRAFT);

        var result = exercise.importProducts(List.of(first, second));

        assertThat(result.products()).isEmpty();
        assertThat(result.problems()).singleElement().extracting(CatalogProblem::code)
                .isEqualTo(CatalogProblemCode.DUPLICATE_SKU);
        verifyNoInteractions(writes, events);
    }

    @Test
    void creaElProductoConSkuNormalizadoYVersionInicial() {
        Product seed = product("p-test", "200", 5, 0);
        String categoryId = seed.categoryId();
        Category category = new Category(categoryId, "Periféricos", null, null);
        when(reads.productBySku("SKU-NUEVO")).thenReturn(Optional.empty());
        when(reads.categoriesByIds(List.of(categoryId))).thenReturn(Map.of(categoryId, category));
        var command = new Create("sku-nuevo", "  Producto de prueba  ", null, categoryId, null, seed.price(),
                "BOG-01", 1, 100, ProductStatus.DRAFT);

        var result = exercise.create(command);

        assertThat(result.problems()).isEmpty();
        assertThat(result.product().id()).startsWith("p-");
        assertThat(result.product().name()).isEqualTo("Producto de prueba");
        assertThat(result.product().sku()).isEqualTo("SKU-NUEVO");
        assertThat(result.product().version()).isZero();
        verify(writes).insert(result.product());
    }
}

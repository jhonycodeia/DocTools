package com.doctools.ejercicios.catalogo.aplicacion;

import com.doctools.ejercicios.catalogo.dominio.CambioLibro;
import com.doctools.ejercicios.catalogo.dominio.Genero;
import com.doctools.ejercicios.catalogo.infraestructura.datos.CatalogoEnMemoria;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Los casos de uso pueden probarse sin Spring ni transporte. */
class EditarCatalogoTest {
    private final CatalogoEnMemoria repositorio = new CatalogoEnMemoria();
    private final List<CambioLibro> eventos = new ArrayList<>();
    private final EditarCatalogo servicio = new EditarCatalogo(repositorio, repositorio, eventos::add);

    @Test
    void emiteEventoUnaVezSiSeRepiteElIsbn() {
        var entrada = new EditarCatalogo.Alta("9789999999999", " Sistemas ", null, Genero.TECNOLOGIA,
                LocalDate.parse("2026-01-10"), "a-01");
        var libro = servicio.alta(entrada);
        assertThat(libro.titulo()).isEqualTo("Sistemas");
        assertThatExceptionOfType(FalloCatalogo.class).isThrownBy(() -> servicio.alta(entrada))
                .satisfies(error -> assertThat(error.codigo()).isEqualTo(FalloCatalogo.Codigo.CONFLICTO));
        assertThat(eventos).containsExactly(new CambioLibro("ALTA", libro));
    }

    @Test
    void omitirSinopsisConservaYNullExplicitoLaBorra() {
        var conservado = servicio.editar(new EditarCatalogo.Parche("l-01", 0, "Otro título", false, null));
        assertThat(conservado.sinopsis()).isEqualTo("Contratos y resolvers");
        var borrado = servicio.editar(new EditarCatalogo.Parche("l-01", 1, null, true, null));
        assertThat(borrado.sinopsis()).isNull();
        assertThat(borrado.version()).isEqualTo(2);
    }

    @Test
    void unAutorDesconocidoImpideElAlta() {
        var entrada = new EditarCatalogo.Alta("9789999999999", "Sistemas", null, Genero.TECNOLOGIA,
                LocalDate.parse("2026-01-10"), "ajeno");
        assertThatExceptionOfType(FalloCatalogo.class).isThrownBy(() -> servicio.alta(entrada))
                .satisfies(error -> assertThat(error.codigo()).isEqualTo(FalloCatalogo.Codigo.ENTRADA_INVALIDA));
        assertThat(eventos).isEmpty();
    }

    @Test
    void soloUnEscritorPuedeConsumirLaMismaVersion() throws Exception {
        var actual = repositorio.porId("l-01").orElseThrow();
        try (var ejecutor = Executors.newVirtualThreadPerTaskExecutor()) {
            var primero = ejecutor.submit(() -> repositorio.reemplazar(actual.editar("A", null), 0));
            var segundo = ejecutor.submit(() -> repositorio.reemplazar(actual.editar("B", null), 0));
            assertThat(List.of(primero.get(), segundo.get())).containsExactlyInAnyOrder(true, false);
        }
    }
}

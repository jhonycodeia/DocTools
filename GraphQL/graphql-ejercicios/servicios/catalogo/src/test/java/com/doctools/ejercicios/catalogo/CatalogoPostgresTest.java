package com.doctools.ejercicios.catalogo;

import com.doctools.ejercicios.catalogo.aplicacion.puerto.EscrituraCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.puerto.LecturaCatalogo;
import com.doctools.ejercicios.catalogo.dominio.Genero;
import com.doctools.ejercicios.catalogo.dominio.Libro;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** Usa PostgreSQL real. Solo elimina la fila creada por esta prueba. */
@SpringBootTest
@ActiveProfiles("postgres")
@EnabledIfEnvironmentVariable(named = "GQL_PROBAR_POSTGRES", matches = "1")
class CatalogoPostgresTest {
    @Autowired LecturaCatalogo lectura;
    @Autowired EscrituraCatalogo escritura;
    @Autowired JdbcClient jdbc;

    @Test
    void compruebaMigracionUnicidadLoteYEscrituraConcurrente() throws Exception {
        assertThat(lectura.autoresPorIds(List.of("a-01")).get("a-01").nombre()).isEqualTo("Ada Salas");
        String id = UUID.randomUUID().toString();
        String isbn = String.format("%013d", java.util.concurrent.ThreadLocalRandom.current().nextLong(8_000_000_000_000L, 9_000_000_000_000L));
        Libro inicial = new Libro(id, isbn, "Prueba PostgreSQL", null, Genero.FICCION,
                LocalDate.parse("2026-12-17"), "a-01", 0);
        assertThat(escritura.insertar(inicial)).isTrue();
        try {
            assertThat(escritura.insertar(inicial)).isFalse();
            assertThat(lectura.librosPorIds(List.of(id, "ausente"))).containsOnlyKeys(id);
            try (var ejecutor = Executors.newVirtualThreadPerTaskExecutor()) {
                var primero = ejecutor.submit(() -> escritura.reemplazar(inicial.editar("A", null), 0));
                var segundo = ejecutor.submit(() -> escritura.reemplazar(inicial.editar("B", "Sinopsis"), 0));
                assertThat(List.of(primero.get(), segundo.get())).containsExactlyInAnyOrder(true, false);
            }
            assertThat(lectura.porIsbn(isbn).orElseThrow().version()).isEqualTo(1);
        } finally {
            jdbc.sql("delete from libro where id = :id").param("id", id).update();
        }
    }
}

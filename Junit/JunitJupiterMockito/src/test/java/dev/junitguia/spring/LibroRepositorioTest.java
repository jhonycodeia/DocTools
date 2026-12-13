package dev.junitguia.spring;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("spring")
@DataJpaTest
class LibroRepositorioTest {
    @Autowired LibroRepositorio libros;
    @Autowired TestEntityManager entidad;

    /** Fuerza el INSERT y limpia la sesión para comprobar la consulta derivada contra H2. */
    @Test
    void buscaPorIsbnEnBaseDeDatos() {
        entidad.persistAndFlush(new Libro("is-100", "Pruebas en Java"));
        entidad.clear();

        assertThat(libros.findByIsbn("is-100")).get().extracting(Libro::getTitulo).isEqualTo("Pruebas en Java");
        assertThat(libros.findByIsbn("sin-libro")).isEmpty();
    }

    /** Carga datos SQL dentro de la transacción de prueba para verificar una consulta sobre filas conocidas. */
    @Test
    @Sql(statements = "insert into libros (id, isbn, titulo) values (9001, 'is-200', 'Júpiter')")
    void consultaDatosPrecargadosPorSql() {
        assertThat(libros.findByIsbn("is-200")).get().extracting(Libro::getTitulo).isEqualTo("Júpiter");
    }
}

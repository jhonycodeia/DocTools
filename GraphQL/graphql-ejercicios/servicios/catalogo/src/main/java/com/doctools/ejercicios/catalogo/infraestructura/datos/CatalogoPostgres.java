package com.doctools.ejercicios.catalogo.infraestructura.datos;

import com.doctools.ejercicios.catalogo.aplicacion.puerto.EscrituraCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.puerto.LecturaCatalogo;
import com.doctools.ejercicios.catalogo.dominio.Autor;
import com.doctools.ejercicios.catalogo.dominio.Genero;
import com.doctools.ejercicios.catalogo.dominio.Libro;
import java.sql.Types;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** El adaptador usa lotes de SQL, unicidad de ISBN y compare-and-set por versión. */
@Repository
@Profile("postgres")
public class CatalogoPostgres implements LecturaCatalogo, EscrituraCatalogo {
    private static final String LIBRO = "select id, isbn, titulo, sinopsis, genero, publicado, autor_id, version from libro ";
    private static final RowMapper<Libro> MAPEAR_LIBRO = (fila, numero) -> new Libro(
            fila.getString("id"), fila.getString("isbn"), fila.getString("titulo"), fila.getString("sinopsis"),
            Genero.valueOf(fila.getString("genero")), fila.getObject("publicado", LocalDate.class),
            fila.getString("autor_id"), fila.getInt("version"));

    private final JdbcClient jdbc;

    public CatalogoPostgres(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Libro> porId(String id) {
        return jdbc.sql(LIBRO + "where id = :id").param("id", id).query(MAPEAR_LIBRO).optional();
    }

    @Override
    public Optional<Libro> porIsbn(String isbn) {
        return jdbc.sql(LIBRO + "where isbn = :isbn").param("isbn", isbn).query(MAPEAR_LIBRO).optional();
    }

    @Override
    public Map<String, Libro> librosPorIds(Collection<String> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return jdbc.sql(LIBRO + "where id in (:ids)").param("ids", ids).query(MAPEAR_LIBRO).list()
                .stream().collect(Collectors.toMap(Libro::id, Function.identity()));
    }

    @Override
    public List<Libro> despuesDe(String id, Genero genero, int limite) {
        String filtro = genero == null ? "" : "and genero = :genero ";
        var consulta = jdbc.sql(LIBRO + "where id > :id " + filtro + "order by id limit :limite")
                .param("id", id == null ? "" : id).param("limite", limite);
        if (genero != null) {
            consulta.param("genero", genero.name());
        }
        return consulta.query(MAPEAR_LIBRO).list();
    }

    @Override
    public Map<String, Autor> autoresPorIds(Collection<String> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return jdbc.sql("select id, nombre from autor where id in (:ids)")
                .param("ids", ids)
                .query((fila, numero) -> new Autor(fila.getString("id"), fila.getString("nombre")))
                .list().stream().collect(Collectors.toMap(Autor::id, Function.identity()));
    }

    @Override
    public boolean insertar(Libro libro) {
        return jdbc.sql("""
                insert into libro(id, isbn, titulo, sinopsis, genero, publicado, autor_id, version)
                values (:id, :isbn, :titulo, :sinopsis, :genero, :publicado, :autor, :version)
                on conflict (isbn) do nothing
                """)
                .param("id", libro.id()).param("isbn", libro.isbn()).param("titulo", libro.titulo())
                .param("sinopsis", libro.sinopsis(), Types.VARCHAR).param("genero", libro.genero().name())
                .param("publicado", libro.publicado()).param("autor", libro.autorId())
                .param("version", libro.version()).update() == 1;
    }

    @Override
    public boolean reemplazar(Libro libro, int versionEsperada) {
        return jdbc.sql("""
                update libro set titulo = :titulo, sinopsis = :sinopsis, version = :version
                where id = :id and version = :esperada
                """)
                .param("titulo", libro.titulo()).param("sinopsis", libro.sinopsis(), Types.VARCHAR)
                .param("version", libro.version()).param("id", libro.id())
                .param("esperada", versionEsperada).update() == 1;
    }
}

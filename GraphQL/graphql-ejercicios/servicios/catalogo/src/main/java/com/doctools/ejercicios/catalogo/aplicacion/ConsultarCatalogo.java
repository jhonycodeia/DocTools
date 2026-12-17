package com.doctools.ejercicios.catalogo.aplicacion;

import com.doctools.ejercicios.catalogo.aplicacion.puerto.LecturaCatalogo;
import com.doctools.ejercicios.catalogo.dominio.Autor;
import com.doctools.ejercicios.catalogo.dominio.Genero;
import com.doctools.ejercicios.catalogo.dominio.Libro;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo.Codigo.ENTRADA_INVALIDA;

/** La consulta por cursor usa el identificador como clave de orden estable. */
public final class ConsultarCatalogo {
    private final LecturaCatalogo lectura;

    public ConsultarCatalogo(LecturaCatalogo lectura) {
        this.lectura = lectura;
    }

    public Libro buscar(String id, String isbn) {
        return id != null ? lectura.porId(id).orElse(null) : lectura.porIsbn(isbn).orElse(null);
    }

    public Map<String, Libro> libros(Collection<String> ids) {
        return lectura.librosPorIds(ids);
    }

    public Map<String, Autor> autores(Collection<String> ids) {
        return lectura.autoresPorIds(ids);
    }

    public Pagina pagina(String despues, Genero genero, int primeros) {
        if (primeros < 1 || primeros > 20) {
            throw new FalloCatalogo(ENTRADA_INVALIDA, "first debe estar entre 1 y 20");
        }
        List<Libro> ventana = lectura.despuesDe(despues, genero, primeros + 1);
        return new Pagina(ventana.subList(0, Math.min(primeros, ventana.size())), ventana.size() > primeros);
    }

    public record Pagina(List<Libro> libros, boolean haySiguiente) {
        public Pagina {
            libros = List.copyOf(libros);
        }
    }
}

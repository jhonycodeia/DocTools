package com.doctools.ejercicios.catalogo.aplicacion;

import com.doctools.ejercicios.catalogo.aplicacion.puerto.EscrituraCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.puerto.LecturaCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.puerto.PublicacionCambios;
import com.doctools.ejercicios.catalogo.dominio.CambioLibro;
import com.doctools.ejercicios.catalogo.dominio.Genero;
import com.doctools.ejercicios.catalogo.dominio.Libro;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo.Codigo.CONFLICTO;
import static com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo.Codigo.ENTRADA_INVALIDA;
import static com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo.Codigo.NO_ENCONTRADO;

/** Casos de uso de escritura, independientes del transporte y de Spring. */
public final class EditarCatalogo {
    private final LecturaCatalogo lectura;
    private final EscrituraCatalogo escritura;
    private final PublicacionCambios cambios;

    public EditarCatalogo(LecturaCatalogo lectura, EscrituraCatalogo escritura, PublicacionCambios cambios) {
        this.lectura = lectura;
        this.escritura = escritura;
        this.cambios = cambios;
    }

    public Libro alta(Alta comando) {
        if (!lectura.autoresPorIds(List.of(comando.autorId())).containsKey(comando.autorId())) {
            throw new FalloCatalogo(ENTRADA_INVALIDA, "El autor no existe");
        }
        Libro nuevo = new Libro(UUID.randomUUID().toString(), comando.isbn(), comando.titulo().strip(),
                comando.sinopsis(), comando.genero(), comando.publicado(), comando.autorId(), 0);
        if (!escritura.insertar(nuevo)) {
            throw new FalloCatalogo(CONFLICTO, "El ISBN ya está registrado");
        }
        cambios.publicar(new CambioLibro("ALTA", nuevo));
        return nuevo;
    }

    public Libro editar(Parche comando) {
        Libro actual = lectura.porId(comando.id())
                .orElseThrow(() -> new FalloCatalogo(NO_ENCONTRADO, "El libro no existe"));
        if (actual.version() != comando.versionEsperada()) {
            throw new FalloCatalogo(CONFLICTO, "La versión del libro cambió");
        }
        String titulo = comando.titulo() == null ? actual.titulo() : comando.titulo().strip();
        String sinopsis = comando.cambiarSinopsis() ? comando.sinopsis() : actual.sinopsis();
        Libro actualizado = actual.editar(titulo, sinopsis);
        if (!escritura.reemplazar(actualizado, comando.versionEsperada())) {
            throw new FalloCatalogo(CONFLICTO, "La versión del libro cambió");
        }
        cambios.publicar(new CambioLibro("EDICION", actualizado));
        return actualizado;
    }

    public record Alta(String isbn, String titulo, String sinopsis, Genero genero,
                       LocalDate publicado, String autorId) {}

    public record Parche(String id, int versionEsperada, String titulo,
                         boolean cambiarSinopsis, String sinopsis) {}
}

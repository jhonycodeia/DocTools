package com.doctools.ejercicios.catalogo.adaptador.graphql;

import com.doctools.ejercicios.catalogo.aplicacion.ConsultarCatalogo.Pagina;
import com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo;
import com.doctools.ejercicios.catalogo.dominio.Genero;
import com.doctools.ejercicios.catalogo.dominio.Libro;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import static com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo.Codigo.ENTRADA_INVALIDA;

/** Adapta la ventana del caso de uso al contrato de conexiones tipo Relay. */
record ConexionLibros(List<Arista> edges, List<Libro> nodes, InfoPagina pageInfo) {
    static ConexionLibros de(Pagina pagina, Genero genero) {
        List<Arista> aristas = pagina.libros().stream()
                .map(libro -> new Arista(cursor(libro.id(), genero), libro)).toList();
        String inicio = aristas.isEmpty() ? null : aristas.getFirst().cursor();
        String fin = aristas.isEmpty() ? null : aristas.getLast().cursor();
        return new ConexionLibros(aristas, pagina.libros(), new InfoPagina(pagina.haySiguiente(), false, inicio, fin));
    }

    static String idDeCursor(String cursor, Genero genero) {
        String prefijo = prefijo(genero);
        if (cursor.length() <= 120) {
            try {
                String texto = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
                if (texto.startsWith(prefijo)) {
                    String id = texto.substring(prefijo.length());
                    if (id.matches("[a-z0-9-]{1,40}")) {
                        return id;
                    }
                }
            } catch (IllegalArgumentException error) {
                throw new FalloCatalogo(ENTRADA_INVALIDA, "Cursor inválido");
            }
        }
        throw new FalloCatalogo(ENTRADA_INVALIDA, "Cursor inválido para el filtro");
    }

    private static String cursor(String id, Genero genero) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString((prefijo(genero) + id).getBytes(StandardCharsets.UTF_8));
    }

    private static String prefijo(Genero genero) {
        return "v1:" + (genero == null ? "todos" : genero.name()) + ":";
    }

    record Arista(String cursor, Libro node) {}
    record InfoPagina(boolean hasNextPage, boolean hasPreviousPage, String startCursor, String endCursor) {}
}

package com.doctools.ejercicios.catalogo.adaptador.graphql;

import com.doctools.ejercicios.catalogo.aplicacion.ConsultarCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.puerto.ConsultaResenas;
import com.doctools.ejercicios.catalogo.dominio.Autor;
import com.doctools.ejercicios.catalogo.dominio.Genero;
import com.doctools.ejercicios.catalogo.dominio.Libro;
import graphql.GraphQLContext;
import graphql.execution.DataFetcherResult;
import graphql.schema.DataFetchingEnvironment;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.dataloader.DataLoader;
import org.springframework.graphql.data.federation.EntityMapping;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.ContextValue;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

/** Resolvers de lectura. Piden datos a los casos de uso según la selección GraphQL. */
@Controller
public class ConsultasGraphQl {
    private final ConsultarCatalogo catalogo;
    private final ConsultaResenas resenas;

    public ConsultasGraphQl(ConsultarCatalogo catalogo, ConsultaResenas resenas) {
        this.catalogo = catalogo;
        this.resenas = resenas;
    }

    @QueryMapping
    String bienvenido(@Argument String nombre) {
        return nombre == null ? "Hola" : "Hola, " + nombre;
    }

    @QueryMapping
    Libro libro(@Argument BuscarLibro por) {
        return catalogo.buscar(por.id(), por.isbn());
    }

    @QueryMapping
    ConexionLibros libros(@Argument int first, @Argument String after, @Argument Genero genero) {
        String ultimoId = after == null ? null : ConexionLibros.idDeCursor(after, genero);
        return ConexionLibros.de(catalogo.pagina(ultimoId, genero, first), genero);
    }

    @QueryMapping
    Object nodo(@Argument String id) {
        Libro libro = catalogo.buscar(id, null);
        return libro != null ? libro : catalogo.autores(List.of(id)).get(id);
    }

    @QueryMapping
    Object buscarResultado(@Argument String id) {
        return nodo(id);
    }

    @QueryMapping
    String correlacion(@ContextValue("correlacion") String id) {
        return id;
    }

    @SchemaMapping(typeName = "Libro", field = "nombre")
    String nombreAnterior(Libro libro) {
        return libro.titulo();
    }

    @SchemaMapping(typeName = "Libro")
    String tituloDestacado(Libro libro) {
        return libro.titulo();
    }

    /** Aísla metadatos para los campos descendientes de esta rama. */
    @QueryMapping
    DataFetcherResult<Libro> vistaLibro(@Argument String id) {
        return DataFetcherResult.<Libro>newResult().data(catalogo.buscar(id, null))
                .localContext(GraphQLContext.of(Map.of("origen", "vista-detallada"))).build();
    }

    @SchemaMapping(typeName = "Libro")
    String origen(DataFetchingEnvironment entorno) {
        Object contextoLocal = entorno.getLocalContext();
        return contextoLocal instanceof GraphQLContext contexto
                ? contexto.getOrDefault("origen", "catalogo") : "catalogo";
    }

    @SchemaMapping(typeName = "Libro")
    CompletableFuture<Autor> autorAlternativo(Libro libro, DataLoader<String, Autor> autoresPorId) {
        return autoresPorId.load(libro.autorId());
    }

    @SchemaMapping(typeName = "Libro")
    Integer totalResenasRemotas(Libro libro) {
        return resenas.contar(libro.id());
    }

    @BatchMapping(typeName = "Libro", field = "autor", maxBatchSize = 20)
    Map<Libro, Autor> autores(List<Libro> libros) {
        Map<String, Autor> autores = catalogo.autores(libros.stream().map(Libro::autorId).distinct().toList());
        return libros.stream().distinct().collect(Collectors.toMap(libro -> libro, libro -> autores.get(libro.autorId())));
    }

    @EntityMapping("Libro")
    Libro entidadLibro(@Argument String id) {
        return catalogo.buscar(id, null);
    }

    record BuscarLibro(String id, String isbn) {}
}

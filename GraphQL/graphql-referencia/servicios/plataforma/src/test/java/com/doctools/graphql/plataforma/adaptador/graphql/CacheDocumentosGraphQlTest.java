package com.doctools.graphql.plataforma.adaptador.graphql;

import com.doctools.graphql.plataforma.adaptador.graphql.CacheDocumentosGraphQl;

import graphql.ExecutionInput;
import graphql.GraphqlErrorBuilder;
import graphql.execution.preparsed.PreparsedDocumentEntry;
import graphql.parser.Parser;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/** Demuestra qué parte de la petición reutiliza la caché del motor. */
class CacheDocumentosGraphQlTest {

    @Test
    void comparteAstAunqueCambienLasVariables() {
        String texto = "query Nodo($id: ID) { nodo(id: $id) { id } }";
        var primero = ExecutionInput.newExecutionInput(texto).variables(Map.of("id", "a")).build();
        var siguiente = ExecutionInput.newExecutionInput(texto).variables(Map.of("id", "b")).build();
        var documento = new PreparsedDocumentEntry(Parser.parse(texto));
        @SuppressWarnings("unchecked")
        Function<ExecutionInput, PreparsedDocumentEntry> parseador = mock(Function.class);
        when(parseador.apply(primero)).thenReturn(documento);
        var cache = new CacheDocumentosGraphQl();

        assertThat(cache.getDocumentAsync(primero, parseador).join()).isSameAs(documento);
        assertThat(cache.getDocumentAsync(siguiente, parseador).join()).isSameAs(documento);
        verify(parseador).apply(primero);
        verifyNoMoreInteractions(parseador);
    }

    @Test
    void noGuardaEntradasInvalidasNiLasProcesaDosVeces() {
        var entrada = ExecutionInput.newExecutionInput("}").build();
        var documento = new PreparsedDocumentEntry(GraphqlErrorBuilder.newError().message("inválido").build());
        @SuppressWarnings("unchecked")
        Function<ExecutionInput, PreparsedDocumentEntry> parseador = mock(Function.class);
        when(parseador.apply(entrada)).thenReturn(documento);
        var cache = new CacheDocumentosGraphQl();

        assertThat(cache.getDocumentAsync(entrada, parseador).join()).isSameAs(documento);
        verify(parseador).apply(entrada);
        assertThat(cache.getDocumentAsync(entrada, parseador).join()).isSameAs(documento);
        verify(parseador, org.mockito.Mockito.times(2)).apply(entrada);
    }
}

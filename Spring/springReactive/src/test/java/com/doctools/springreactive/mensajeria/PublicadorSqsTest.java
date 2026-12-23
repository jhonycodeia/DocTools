package com.doctools.springreactive.mensajeria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.test.StepVerifier;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class PublicadorSqsTest {
    private static final String COLA = "https://sqs.us-east-1.amazonaws.com/123456789012/lab";
    private final JsonMapper json = new JsonMapper();
    private final EventoSolicitud solicitud = new EventoSolicitud(EventoSolicitud.TipoEvento.PRODUCTO_CREADO, " p-1 ");

    @Mock
    private SqsAsyncClient cliente;

    @Test
    void enviaAlSuscribirseYDevuelveLaConfirmacion() {
        var resultado = new PublicadorSqs(cliente, json, COLA).publicar(solicitud);
        verifyNoInteractions(cliente);
        when(cliente.sendMessage(any(SendMessageRequest.class))).thenReturn(CompletableFuture.completedFuture(
                SendMessageResponse.builder().messageId("sqs-1").build()));

        StepVerifier.create(resultado).assertNext(confirmacion -> assertEquals("sqs-1", confirmacion.mensajeId()))
                .expectComplete().verify(Duration.ofSeconds(5));
        var enviado = ArgumentCaptor.forClass(SendMessageRequest.class);
        verify(cliente).sendMessage(enviado.capture());
        assertEquals(COLA, enviado.getValue().queueUrl());
        assertEquals("p-1", json.readTree(enviado.getValue().messageBody()).get("referencia").asString());
    }

    @Test
    void devuelve503AnteUnFalloDelSdk() {
        when(cliente.sendMessage(any(SendMessageRequest.class))).thenReturn(CompletableFuture.failedFuture(
                SdkClientException.create("cola inaccesible")));

        StepVerifier.create(new PublicadorSqs(cliente, json, COLA).publicar(solicitud))
                .expectErrorSatisfies(error -> assertEquals(HttpStatus.SERVICE_UNAVAILABLE,
                        ((ResponseStatusException) error).getStatusCode()))
                .verify(Duration.ofSeconds(5));
    }
}

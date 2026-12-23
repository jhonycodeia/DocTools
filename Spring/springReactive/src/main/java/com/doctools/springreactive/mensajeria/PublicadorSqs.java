package com.doctools.springreactive.mensajeria;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import tools.jackson.databind.json.JsonMapper;

@Service
@Profile("sqs")
public class PublicadorSqs {
    private final SqsAsyncClient cliente;
    private final JsonMapper json;
    private final String cola;

    public PublicadorSqs(SqsAsyncClient cliente, JsonMapper json, @Value("${lab.sqs.cola-url}") String cola) {
        if (cola.isBlank()) {
            throw new IllegalArgumentException("Define LAB_SQS_QUEUE_URL al activar el perfil sqs");
        }
        this.cliente = cliente;
        this.json = json;
        this.cola = cola;
    }

    public Mono<Confirmacion> publicar(EventoSolicitud solicitud) {
        return Mono.defer(() -> {
                    var evento = new Evento(UUID.randomUUID().toString(), solicitud.tipo(), solicitud.referencia().trim());
                    var mensaje = SendMessageRequest.builder().queueUrl(cola)
                            .messageBody(json.writeValueAsString(evento)).build();
                    return Mono.fromFuture(() -> cliente.sendMessage(mensaje))
                            .map(respuesta -> new Confirmacion(evento.eventoId(), respuesta.messageId()));
                })
                // La búsqueda inicial de credenciales del SDK puede bloquear antes de obtener el futuro.
                .subscribeOn(Schedulers.boundedElastic())
                .onErrorMap(SdkException.class, error ->
                        new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SQS no confirmó el envío", error));
    }

    public record Evento(String eventoId, EventoSolicitud.TipoEvento tipo, String referencia) {
    }

    public record Confirmacion(String eventoId, String mensajeId) {
    }
}

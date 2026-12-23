package com.doctools.springreactive.mensajeria;

import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/** Devuelve 202 cuando SQS confirma el envío. Lambda procesa el mensaje en otro flujo. */
@RestController
@Profile("sqs")
@RequestMapping("/api/mensajeria")
public class MensajeriaController {
    private final PublicadorSqs publicador;

    public MensajeriaController(PublicadorSqs publicador) {
        this.publicador = publicador;
    }

    @PostMapping("/eventos")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Mono<PublicadorSqs.Confirmacion> encolar(@RequestBody @Valid EventoSolicitud evento) {
        return publicador.publicar(evento);
    }
}

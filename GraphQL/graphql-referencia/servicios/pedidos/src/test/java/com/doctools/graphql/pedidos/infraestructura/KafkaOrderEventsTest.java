package com.doctools.graphql.pedidos.infraestructura;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.doctools.graphql.pedidos.aplicacion.EventWakeups;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.Outbox;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderPlaced;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class KafkaOrderEventsTest {

    private static final String TOPIC = "pedidos.test.v1";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC);
    private static final OffsetDateTime NOW = OffsetDateTime.now(CLOCK);
    private static final OrderPlaced EVENT = new OrderPlaced(11, "o-11", NOW, 200);

    @Mock Outbox outbox;
    @Mock KafkaTemplate<String, String> kafka;
    @Mock EventWakeups signals;

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void registraPublicacionSoloDespuesDeLaConfirmacionDelBroker() {
        when(outbox.unpublished(25)).thenReturn(List.of(EVENT));
        when(kafka.send(eq(TOPIC), eq(EVENT.orderId()), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));

        service().publishPending();

        var payload = ArgumentCaptor.forClass(String.class);
        verify(kafka).send(eq(TOPIC), eq(EVENT.orderId()), payload.capture());
        verify(outbox).markPublished(EVENT.sequence(), NOW);
        var message = json.readTree(payload.getValue());
        assertThat(message.path("kind").asString()).isEqualTo("PLACED");
        assertThat(message.path("sequence").asLong()).isEqualTo(EVENT.sequence());
        assertThat(message.has("customer")).isFalse();

        service().wakeSubscriptions(payload.getValue());
        verify(signals).signal(EVENT.sequence());
    }

    @Test
    void conservaElEventoPendienteCuandoElBrokerLoRechaza() {
        when(outbox.unpublished(25)).thenReturn(List.of(EVENT));
        when(kafka.send(eq(TOPIC), eq(EVENT.orderId()), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("Broker indisponible")));

        service().publishPending();

        verify(outbox, never()).markPublished(EVENT.sequence(), NOW);
    }

    private KafkaOrderEvents service() {
        return new KafkaOrderEvents(outbox, kafka, json, signals, CLOCK, TOPIC);
    }
}

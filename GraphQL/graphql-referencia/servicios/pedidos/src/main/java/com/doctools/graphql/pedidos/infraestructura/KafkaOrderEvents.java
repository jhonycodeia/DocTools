package com.doctools.graphql.pedidos.infraestructura;

import com.doctools.graphql.pedidos.aplicacion.EventWakeups;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.Outbox;
import com.doctools.graphql.pedidos.dominio.OrderEvent;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderPlaced;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderStatusChanged;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import tools.jackson.databind.ObjectMapper;

/** Adaptadores Kafka del contrato de integración v1, habilitados con el perfil kafka. */
@Configuration(proxyBeanMethods = false)
@Profile("kafka")
public class KafkaOrderEvents {

    private static final Logger LOG = LoggerFactory.getLogger(KafkaOrderEvents.class);

    private final Outbox outbox;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;
    private final EventWakeups wakeups;
    private final Clock clock;
    private final String topic;

    public KafkaOrderEvents(Outbox outbox, KafkaTemplate<String, String> kafka,
                            ObjectMapper json, EventWakeups wakeups, Clock clock,
                            @Value("${pedidos.kafka.topic}") String topic) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.json = json;
        this.wakeups = wakeups;
        this.clock = clock;
        this.topic = topic;
    }

    @Bean
    NewTopic pedidosTopic() {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Scheduled(fixedDelayString = "${pedidos.kafka.flush-delay:PT2S}")
    void publishPending() {
        for (OrderEvent event : outbox.unpublished(25)) {
            try {
                kafka.send(topic, event.orderId(), json.writeValueAsString(Message.from(event)))
                        .get(6, TimeUnit.SECONDS);
                outbox.markPublished(event.sequence(), OffsetDateTime.now(clock));
            }
            catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
            catch (ExecutionException | TimeoutException | RuntimeException unavailable) {
                LOG.warn("Publicación aplazada para la secuencia {}", event.sequence(), unavailable);
                return;
            }
        }
    }

    // Cada instancia recibe avisos para sus conexiones WebSocket locales.
    @KafkaListener(topics = "${pedidos.kafka.topic}", groupId = "doctools-pedidos-websocket-${random.uuid}")
    void wakeSubscriptions(String payload) {
        Message message = json.readValue(payload, Message.class);
        wakeups.signal(message.sequence());
    }

    /** Sobre versionado sin datos personales. El consumidor puede deduplicar por orderId y sequence. */
    record Message(String orderId, long sequence, String occurredAt, String kind,
                   Long totalCents, String previousStatus, String status, Integer version) {

        static Message from(OrderEvent event) {
            return switch (event) {
                case OrderPlaced placed -> new Message(placed.orderId(), placed.sequence(),
                        placed.occurredAt().toString(), placed.getKind().name(), placed.totalCents(), null, null, 0);
                case OrderStatusChanged changed -> new Message(changed.orderId(), changed.sequence(),
                        changed.occurredAt().toString(), changed.getKind().name(), null,
                        changed.previousStatus().name(), changed.status().name(), changed.version());
            };
        }
    }
}

package dev.rabbithq.lab.rabbit;

import dev.rabbithq.lab.application.Exercise.Receipt;
import dev.rabbithq.lab.application.Journal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/** Publica mensajes persistentes y comprueba tanto confirmación como devolución mandatory. */
@Component
public class AmqpSupport {
    private final RabbitTemplate rabbit;
    private final Journal journal;

    public AmqpSupport(RabbitTemplate rabbit,
            Journal journal) {
        this.rabbit = rabbit;
        this.journal = journal;
    }

    public Receipt publish(String exchange, String key, String text) {
        return publish(exchange, key, UUID.randomUUID(), text, builder -> {});
    }

    public Receipt publish(String exchange, String key, UUID id, String text, Consumer<MessageBuilder> metadata) {
        var builder = MessageBuilder.withBody(text.getBytes(StandardCharsets.UTF_8));
        builder.setMessageId(id.toString())
                .setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN)
                .setContentEncoding(StandardCharsets.UTF_8.name())
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        metadata.accept(builder);
        send(exchange, key, builder.build());
        return new Receipt(id, "confirmado", "RabbitMQ confirmó la publicación");
    }

    public void send(String exchange, String key, Message message) {
        // La correlación de confirmación es por intento de envío, incluso al repetir el mismo message_id.
        var correlation = new CorrelationData(UUID.randomUUID().toString());
        rabbit.send(exchange, key, message, correlation);
        try {
            var confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (!confirm.ack()) {
                throw new IllegalStateException("RabbitMQ rechazó la publicación: " + confirm.reason());
            }
            var returned = correlation.getReturned();
            if (returned != null) {
                throw new Unroutable("Sin ruta para exchange=%s, key=%s".formatted(exchange, key));
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió la espera de confirmación", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("No se obtuvo confirmación. El resultado puede ser ambiguo.", exception);
        }
    }

    public void observe(String exercise, Message message, String detail) {
        var properties = message.getMessageProperties();
        journal.record(exercise, properties.getConsumerQueue(), properties.getMessageId(),
                new String(message.getBody(), StandardCharsets.UTF_8), detail);
    }

    public static final class Unroutable extends RuntimeException {
        public Unroutable(String message) {
            super(message);
        }
    }
}

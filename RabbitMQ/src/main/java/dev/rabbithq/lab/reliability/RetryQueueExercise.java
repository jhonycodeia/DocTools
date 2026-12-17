package dev.rabbithq.lab.reliability;

import com.rabbitmq.client.Channel;
import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import java.io.IOException;
import java.util.UUID;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Conserva message_id, espera un TTL por reintento y envía los fallos agotados a la DLQ. */
@Configuration(proxyBeanMethods = false)
public class RetryQueueExercise implements Exercise {
    private final AmqpSupport amqp;

    public RetryQueueExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String INPUT = "lab.retry.work";
    private static final String RETRY = "lab.retry.wait";
    private static final String DEAD = "lab.retry.dead";
    private static final String DLX = "lab.retry.dlx";
    private static final String ATTEMPT = "lab-attempt";
    static final int MAX_RETRIES = 2;

    @Bean
    Declarables retryTopology() {
        var work = QueueBuilder.durable(INPUT).classic()
                .deadLetterExchange(DLX).deadLetterRoutingKey("failed").build();
        var delay = QueueBuilder.durable(RETRY).classic().ttl(1000)
                .deadLetterExchange("").deadLetterRoutingKey(INPUT).build();
        var dlx = new DirectExchange(DLX);
        var dead = QueueBuilder.durable(DEAD).classic().build();
        return new Declarables(work, delay, dlx, dead, BindingBuilder.bind(dead).to(dlx).with("failed"));
    }

    @Override
    public String id() {
        return "retry";
    }

    @Override
    public Receipt execute(Command command) {
        String mode = command.optionOr("transient");
        if (!mode.equals("transient") && !mode.equals("permanent")) {
            throw new IllegalArgumentException("option debe ser transient o permanent");
        }
        return amqp.publish("", INPUT, UUID.randomUUID(), command.text(),
                builder -> builder.setHeader("lab-mode", mode).setHeader(ATTEMPT, 0));
    }

    static boolean succeeds(String mode, int attempt) {
        return "transient".equals(mode) && attempt >= 1;
    }

    @RabbitListener(queues = INPUT, ackMode = "MANUAL")
    void receive(Message message, Channel channel) throws IOException {
        var properties = message.getMessageProperties();
        long tag = properties.getDeliveryTag();
        int attempt = ((Number) properties.getHeaders().getOrDefault(ATTEMPT, 0)).intValue();
        String mode = properties.getHeader("lab-mode");
        if (succeeds(mode, attempt)) {
            amqp.observe(id(), message, "recuperado en intento=" + attempt);
            channel.basicAck(tag, false);
            return;
        }
        if (attempt >= MAX_RETRIES) {
            amqp.observe(id(), message, "agotado en intento=" + attempt);
            channel.basicNack(tag, false, false);
            return;
        }
        var retry = MessageBuilder.fromClonedMessage(message).setHeader(ATTEMPT, attempt + 1).build();
        try {
            amqp.send("", RETRY, retry);
        } catch (RuntimeException exception) {
            // En este laboratorio se conserva el fallo en DLQ ante una indisponibilidad de la ruta de reintento.
            amqp.observe(id(), message, "error al publicar reintento");
            channel.basicNack(tag, false, false);
            return;
        }
        amqp.observe(id(), message, "reintento programado=" + (attempt + 1));
        channel.basicAck(tag, false);
    }

    @RabbitListener(queues = DEAD)
    void inspect(Message message) {
        amqp.observe(id(), message, "x-death=" + message.getMessageProperties().getXDeathHeader());
    }
}

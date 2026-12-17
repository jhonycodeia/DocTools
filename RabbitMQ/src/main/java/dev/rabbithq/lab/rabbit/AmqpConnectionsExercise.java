package dev.rabbithq.lab.rabbit;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Return;
import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.application.Journal;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Abre una única conexión AMQP y usa dos canales con ciclos de vida independientes. */
@Configuration(proxyBeanMethods = false)
public class AmqpConnectionsExercise implements Exercise {
    private static final String QUEUE = "lab.amqp.connections";
    private final CachingConnectionFactory connections;
    private final AmqpSupport amqp;
    private final Journal journal;

    public AmqpConnectionsExercise(CachingConnectionFactory connections, AmqpSupport amqp, Journal journal) {
        this.connections = connections;
        this.amqp = amqp;
        this.journal = journal;
    }

    @Bean
    static Queue amqpConnectionsQueue() {
        return QueueBuilder.durable(QUEUE).classic().build();
    }

    @Override
    public String id() {
        return "amqp-connections";
    }

    @Override
    public Receipt execute(Command command) {
        var id = UUID.randomUUID();
        String name = "lab-amqp-connections-" + id;
        String detail;
        // La fábrica nativa hereda host, autenticación y TLS. Cada ejecución posee su conexión de práctica.
        try (var connection = connections.getRabbitConnectionFactory().newConnection(name);
                var publisher = connection.openChannel().orElseThrow(AmqpConnectionsExercise::channelUnavailable)) {
            int topologyChannel;
            try (var topology = connection.openChannel().orElseThrow(AmqpConnectionsExercise::channelUnavailable)) {
                topologyChannel = topology.getChannelNumber();
                topology.queueDeclare(QUEUE, true, false, false, Map.of("x-queue-type", "classic"));
            }

            // El segundo canal puede seguir publicando una vez cerrado el canal de topología.
            var returned = new AtomicReference<Return>();
            publisher.addReturnListener(returned::set);
            publisher.confirmSelect();
            var properties = new AMQP.BasicProperties.Builder().messageId(id.toString()).deliveryMode(2)
                    .contentType("text/plain").contentEncoding("UTF-8")
                    .headers(Map.of("lab-connection", name)).build();
            publisher.basicPublish("", QUEUE, true, properties, command.text().getBytes(StandardCharsets.UTF_8));
            publisher.waitForConfirmsOrDie(5000);
            if (returned.get() != null) {
                throw new AmqpSupport.Unroutable("Sin ruta hacia " + QUEUE);
            }
            detail = "topología=%d (cerrado), publicación=%d, heartbeat=%ds"
                    .formatted(topologyChannel, publisher.getChannelNumber(), connection.getHeartbeat());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió la confirmación AMQP", exception);
        } catch (IOException | TimeoutException exception) {
            throw new IllegalStateException("La operación AMQP quedó inconclusa", exception);
        }
        journal.record(id(), name, id.toString(), command.text(), detail + "; conexión cerrada");
        return new Receipt(id, "confirmado", detail + "; conexión cerrada");
    }

    @RabbitListener(queues = QUEUE)
    void receive(Message message) {
        amqp.observe(id(), message, "publicado desde " + message.getMessageProperties().getHeaders().get("lab-connection"));
    }

    private static IllegalStateException channelUnavailable() {
        return new IllegalStateException("No se pudo abrir un canal. Revisa el límite de canales negociado.");
    }
}

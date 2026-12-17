package dev.rabbithq.lab.stream;

import com.rabbitmq.stream.ByteCapacity;
import com.rabbitmq.stream.Environment;
import com.rabbitmq.stream.EnvironmentBuilder;
import com.rabbitmq.stream.Message;
import com.rabbitmq.stream.MessageHandler;
import com.rabbitmq.stream.Producer;
import dev.rabbithq.lab.application.Exercise.Receipt;
import dev.rabbithq.lab.application.Journal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;

/** Conexión nativa independiente del canal AMQP 0-9-1. Spring cierra el Environment al salir. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lab.streams.enabled", havingValue = "true")
public class StreamSupport {
    @Bean(destroyMethod = "close")
    Environment streamEnvironment(
            @Value("${lab.streams.host}") String host,
            @Value("${lab.streams.port}") int port,
            @Value("${spring.rabbitmq.virtual-host}") String vhost,
            @Value("${spring.rabbitmq.username}") String username,
            @Value("${spring.rabbitmq.password}") String password,
            @Value("${lab.streams.tls}") boolean tls) {
        return connectionBuilder(host, port, vhost, username, password, tls).build();
    }

    static EnvironmentBuilder connectionBuilder(String host, int port, String vhost, String username,
            String password, boolean tls) {
        var builder = Environment.builder().host(host).port(port).virtualHost(vhost)
                .username(username).password(password).rpcTimeout(Duration.ofSeconds(5));
        if (tls) {
            builder.tls();
        }
        return builder;
    }

    static void create(Environment environment, String name) {
        environment.streamCreator().stream(name).maxAge(Duration.ofDays(7))
                .maxLengthBytes(ByteCapacity.MB(128)).maxSegmentSizeBytes(ByteCapacity.MB(16)).create();
    }

    static Message message(Producer producer, UUID id, String text, String key) {
        return producer.messageBuilder().properties().messageId(id.toString()).messageBuilder()
                .applicationProperties().entry("key", key).messageBuilder()
                .addData(text.getBytes(StandardCharsets.UTF_8)).build();
    }

    static Receipt send(Producer producer, UUID id, Message message) {
        var result = new CompletableFuture<Receipt>();
        producer.send(message, status -> {
            if (status.isConfirmed()) {
                result.complete(new Receipt(id, "confirmado", "RabbitMQ Stream confirmó la publicación"));
            } else {
                result.completeExceptionally(new IllegalStateException("Código Stream=" + status.getCode()));
            }
        });
        return await(result);
    }

    static <T> T await(CompletableFuture<T> result) {
        try {
            return result.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió la operación Stream", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Operación Stream inconclusa: " + exception.getMessage(), exception);
        }
    }

    static void observe(Journal journal, String id, MessageHandler.Context context, Message message, String detail) {
        journal.record(id, context.stream(), message.getProperties().getMessageIdAsString(),
                new String(message.getBodyAsBinary(), StandardCharsets.UTF_8),
                "offset=" + context.offset() + " " + detail);
    }
}

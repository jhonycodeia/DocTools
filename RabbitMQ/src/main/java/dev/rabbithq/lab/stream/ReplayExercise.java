package dev.rabbithq.lab.stream;

import com.rabbitmq.stream.Environment;
import com.rabbitmq.stream.OffsetSpecification;
import com.rabbitmq.stream.Producer;
import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.application.Journal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/** Registro retenido por segmento. Cada replay crea una suscripción de lectura que cierra al terminar. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lab.streams.enabled", havingValue = "true")
public class ReplayExercise implements Exercise, ApplicationRunner {
    private final Environment environment;
    private final Journal journal;
    private final boolean consumers;

    public ReplayExercise(Environment environment, Journal journal,
            @Value("${lab.consumers}") boolean consumers) {
        this.environment = environment;
        this.journal = journal;
        this.consumers = consumers;
    }

    private static final String STREAM = "lab.stream.replay";
    private Producer producer;

    @Override
    public void run(ApplicationArguments args) {
        StreamSupport.create(environment, STREAM);
        producer = environment.producerBuilder().stream(STREAM).build();
        if (consumers) {
            environment.consumerBuilder().stream(STREAM).offset(OffsetSpecification.next())
                    .messageHandler((context, message) -> StreamSupport.observe(journal, id(), context, message, "en vivo"))
                    .build();
        }
    }

    @Override
    public String id() {
        return "stream-replay";
    }

    @Override
    public Receipt execute(Command command) {
        String operation = command.optionOr("publish");
        if ("publish".equals(operation)) {
            var id = UUID.randomUUID();
            return StreamSupport.send(producer, id, StreamSupport.message(producer, id, command.text(), ""));
        }
        var offset = switch (operation) {
            case "first" -> OffsetSpecification.first();
            case "last" -> OffsetSpecification.last();
            case "next" -> OffsetSpecification.next();
            case "offset" -> OffsetSpecification.offset(requiredNumber(command));
            case "timestamp" -> OffsetSpecification.timestamp(requiredNumber(command));
            default -> throw new IllegalArgumentException("option debe ser publish, first, last, next, offset o timestamp");
        };
        var result = new CompletableFuture<Receipt>();
        try (var ignored = environment.consumerBuilder().stream(STREAM).offset(offset)
                .messageHandler((context, message) -> {
                    if (!result.isDone()) {
                        StreamSupport.observe(journal, id(), context, message, "replay");
                        result.complete(new Receipt(UUID.fromString(message.getProperties().getMessageIdAsString()),
                                "reproducido", "offset=" + context.offset()));
                    }
                }).build()) {
            return StreamSupport.await(result);
        }
    }

    private static long requiredNumber(Command command) {
        if (command.number() == null || command.number() < 0) {
            throw new IllegalArgumentException("number debe contener el offset o timestamp epoch en ms");
        }
        return command.number();
    }
}

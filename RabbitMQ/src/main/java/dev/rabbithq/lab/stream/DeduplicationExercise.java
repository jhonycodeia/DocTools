package dev.rabbithq.lab.stream;

import com.rabbitmq.stream.Environment;
import com.rabbitmq.stream.OffsetSpecification;
import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.application.Journal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/** RabbitMQ guarda el mayor publishing ID por nombre de productor y stream. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lab.streams.enabled", havingValue = "true")
public class DeduplicationExercise implements Exercise, ApplicationRunner {
    private final Environment environment;
    private final Journal journal;
    private final boolean consumers;

    public DeduplicationExercise(Environment environment, Journal journal,
            @Value("${lab.consumers}") boolean consumers) {
        this.environment = environment;
        this.journal = journal;
        this.consumers = consumers;
    }

    private static final String STREAM = "lab.stream.dedup";

    @Override
    public void run(ApplicationArguments args) {
        StreamSupport.create(environment, STREAM);
        if (consumers) {
            environment.consumerBuilder().stream(STREAM).offset(OffsetSpecification.next())
                    .messageHandler((context, message) -> StreamSupport.observe(journal, id(), context, message, "único"))
                    .build();
        }
    }

    @Override
    public String id() {
        return "stream-dedup";
    }

    @Override
    public synchronized Receipt execute(Command command) {
        if (command.number() == null || command.number() < 1) {
            throw new IllegalArgumentException("number debe contener un publishing ID mayor o igual a 1");
        }
        // Usa un solo proceso para publicar con el mismo nombre. synchronized ordena llamadas de esta JVM.
        String name = command.keyOr("lab-producer-v1");
        try (var producer = environment.producerBuilder().stream(STREAM).name(name).build()) {
            var id = UUID.randomUUID();
            var message = producer.messageBuilder().publishingId(command.number())
                    .properties().messageId(id.toString()).messageBuilder()
                    .addData(command.text().getBytes(StandardCharsets.UTF_8)).build();
            StreamSupport.send(producer, id, message);
            return new Receipt(id, "confirmado", "publishing ID=" + command.number() + "; el broker también confirma duplicados");
        }
    }
}

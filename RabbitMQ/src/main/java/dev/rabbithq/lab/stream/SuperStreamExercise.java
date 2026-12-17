package dev.rabbithq.lab.stream;

import com.rabbitmq.stream.ByteCapacity;
import com.rabbitmq.stream.Environment;
import com.rabbitmq.stream.OffsetSpecification;
import com.rabbitmq.stream.Producer;
import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.application.Journal;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/** Tres particiones y hash por cliente. El orden del log se garantiza dentro de cada partición. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lab.streams.enabled", havingValue = "true")
public class SuperStreamExercise implements Exercise, ApplicationRunner {
    private final Environment environment;
    private final Journal journal;
    private final boolean consumers;

    public SuperStreamExercise(Environment environment, Journal journal,
            @Value("${lab.consumers}") boolean consumers) {
        this.environment = environment;
        this.journal = journal;
        this.consumers = consumers;
    }

    private static final String SUPER = "lab.stream.super";
    private Producer producer;

    @Override
    public void run(ApplicationArguments args) {
        environment.streamCreator().stream(SUPER).maxAge(Duration.ofDays(7))
                .maxLengthBytes(ByteCapacity.MB(128)).maxSegmentSizeBytes(ByteCapacity.MB(16))
                .superStream().partitions(3).creator().create();
        producer = environment.producerBuilder().superStream(SUPER)
                .routing(message -> message.getApplicationProperties().get("key").toString())
                .producerBuilder().build();
        if (consumers) {
            environment.consumerBuilder().superStream(SUPER).name("lab-super-group-v1")
                    .singleActiveConsumer().offset(OffsetSpecification.first()).autoTrackingStrategy()
                    .messageCountBeforeStorage(10).flushInterval(Duration.ofSeconds(2)).builder()
                    .messageHandler((context, message) -> StreamSupport.observe(journal, id(), context, message,
                            "cliente=" + message.getApplicationProperties().get("key")))
                    .build();
        }
    }

    @Override
    public String id() {
        return "super-stream";
    }

    @Override
    public Receipt execute(Command command) {
        var id = UUID.randomUUID();
        return StreamSupport.send(producer, id,
                StreamSupport.message(producer, id, command.text(), command.keyOr("client-1")));
    }
}

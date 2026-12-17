package dev.rabbithq.lab.stream;

import com.rabbitmq.stream.Environment;
import com.rabbitmq.stream.OffsetSpecification;
import com.rabbitmq.stream.Producer;
import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.application.Journal;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/** Guarda el offset después del efecto observado. El nombre identifica a la proyección. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lab.streams.enabled", havingValue = "true")
public class OffsetTrackingExercise implements Exercise, ApplicationRunner {
    private final Environment environment;
    private final Journal journal;
    private final boolean consumers;
    private final String trackingName;

    public OffsetTrackingExercise(Environment environment, Journal journal,
            @Value("${lab.consumers}") boolean consumers,
            @Value("${LAB_TRACKING_NAME:lab-projection-v1}") String trackingName) {
        this.environment = environment;
        this.journal = journal;
        this.consumers = consumers;
        this.trackingName = trackingName;
    }

    private static final String STREAM = "lab.stream.offset";
    private Producer producer;

    @Override
    public void run(ApplicationArguments args) {
        StreamSupport.create(environment, STREAM);
        producer = environment.producerBuilder().stream(STREAM).build();
        if (consumers) {
            environment.consumerBuilder().stream(STREAM).name(trackingName).offset(OffsetSpecification.first())
                    .manualTrackingStrategy().builder().messageHandler((context, message) -> {
                        StreamSupport.observe(journal, id(), context, message, "checkpoint solicitado");
                        context.storeOffset();
                    }).build();
        }
    }

    @Override
    public String id() {
        return "stream-offset";
    }

    @Override
    public Receipt execute(Command command) {
        var id = UUID.randomUUID();
        return StreamSupport.send(producer, id, StreamSupport.message(producer, id, command.text(), ""));
    }
}

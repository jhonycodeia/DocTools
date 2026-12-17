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

/** El filtro del servidor reduce tráfico. El postFilter del cliente descarta falsos positivos. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lab.streams.enabled", havingValue = "true")
public class FilteringExercise implements Exercise, ApplicationRunner {
    private final Environment environment;
    private final Journal journal;
    private final boolean consumers;

    public FilteringExercise(Environment environment, Journal journal,
            @Value("${lab.consumers}") boolean consumers) {
        this.environment = environment;
        this.journal = journal;
        this.consumers = consumers;
    }

    private static final String STREAM = "lab.stream.filter";
    private Producer producer;

    @Override
    public void run(ApplicationArguments args) {
        StreamSupport.create(environment, STREAM);
        producer = environment.producerBuilder().stream(STREAM)
                .filterValue(message -> message.getApplicationProperties().get("key").toString()).build();
        if (consumers) {
            environment.consumerBuilder().stream(STREAM).offset(OffsetSpecification.next())
                    .filter().values("co").postFilter(message -> "co".equals(message.getApplicationProperties().get("key")))
                    .builder().messageHandler((context, message) -> StreamSupport.observe(journal, id(), context, message, "región co"))
                    .build();
        }
    }

    @Override
    public String id() {
        return "stream-filter";
    }

    @Override
    public Receipt execute(Command command) {
        var id = UUID.randomUUID();
        return StreamSupport.send(producer, id,
                StreamSupport.message(producer, id, command.text(), command.keyOr("co")));
    }
}

package dev.rabbithq.lab.stream;

import com.rabbitmq.stream.Environment;
import com.rabbitmq.stream.OffsetSpecification;
import com.rabbitmq.stream.Producer;
import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.application.Journal;
import java.time.Duration;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Usa un Environment identificable para ver el descubrimiento y las conexiones del protocolo Stream. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lab.streams.enabled", havingValue = "true")
public class StreamConnectionsExercise implements Exercise, ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(StreamConnectionsExercise.class);
    private static final String STREAM = "lab.stream.connections";
    private static final String ENVIRONMENT_ID = "lab-stream-connections-" + ProcessHandle.current().pid();
    private final Environment environment;
    private final Journal journal;
    private final boolean consumers;
    private Producer producer;

    public StreamConnectionsExercise(@Qualifier("connectionsStreamEnvironment") Environment environment,
            Journal journal, @Value("${lab.consumers}") boolean consumers) {
        this.environment = environment;
        this.journal = journal;
        this.consumers = consumers;
    }

    @Bean(destroyMethod = "close", defaultCandidate = false)
    static Environment connectionsStreamEnvironment(
            @Value("${lab.streams.host}") String host, @Value("${lab.streams.port}") int port,
            @Value("${spring.rabbitmq.virtual-host}") String vhost,
            @Value("${spring.rabbitmq.username}") String username,
            @Value("${spring.rabbitmq.password}") String password, @Value("${lab.streams.tls}") boolean tls) {
        LOG.info("stream-connections ambiente={} bootstrap={}:{}", ENVIRONMENT_ID, host, port);
        return StreamSupport.connectionBuilder(host, port, vhost, username, password, tls)
                .id(ENVIRONMENT_ID)
                .requestedHeartbeat(Duration.ofSeconds(30))
                .locatorConnectionCount(1)
                .addressResolver(address -> {
                    LOG.info("stream-connections ambiente={} destino={}:{}", ENVIRONMENT_ID, address.host(), address.port());
                    return address;
                })
                .build();
    }

    @Override
    public void run(ApplicationArguments args) {
        StreamSupport.create(environment, STREAM);
        producer = environment.producerBuilder().stream(STREAM).build();
        if (consumers) {
            environment.consumerBuilder().stream(STREAM).offset(OffsetSpecification.next())
                    .messageHandler((context, message) -> StreamSupport.observe(journal, id(), context, message,
                            "protocolo=stream ambiente=" + ENVIRONMENT_ID))
                    .build();
        }
    }

    @Override
    public String id() {
        return "stream-connections";
    }

    @Override
    public Receipt execute(Command command) {
        var id = UUID.randomUUID();
        var receipt = StreamSupport.send(producer, id, StreamSupport.message(producer, id, command.text(), ""));
        return new Receipt(receipt.id(), receipt.status(), "publicado por " + ENVIRONMENT_ID);
    }
}

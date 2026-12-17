package dev.rabbithq.lab.event;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import java.util.UUID;
import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/** Outbox transaccional e inbox idempotente. PostgreSQL se activa con el perfil outbox. */
@Configuration(proxyBeanMethods = false)
@Profile("outbox")
@EnableScheduling
public class OutboxExercise implements Exercise, SmartInitializingSingleton {
    private static final String QUEUE = "lab.outbox.events";
    private static final String DEAD = "lab.outbox.dead";
    private final AmqpSupport amqp;
    private final ObjectMapper json;
    private final JdbcTemplate sql;
    private final TransactionTemplate tx;

    public OutboxExercise(AmqpSupport amqp, ObjectMapper json,
            @Value("${LAB_DB_URL:jdbc:postgresql://localhost:5432/rabbitmq_lab}") String url,
            @Value("${LAB_DB_USERNAME}") String username, @Value("${LAB_DB_PASSWORD}") String password) {
        this.amqp = amqp;
        this.json = json;
        var dataSource = new DriverManagerDataSource(url, username, password);
        this.sql = new JdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(new JdbcTransactionManager(dataSource));
    }

    @Override
    public void afterSingletonsInstantiated() {
        tx.executeWithoutResult(status -> sql.execute((ConnectionCallback<Void>) connection -> {
            // Evita que dos procesos inicialicen el esquema a la vez.
            try (var statement = connection.createStatement()) {
                statement.execute("SELECT pg_advisory_xact_lock(747281)");
            }
            new ResourceDatabasePopulator(new ClassPathResource("db/outbox.sql")).populate(connection);
            return null;
        }));
    }

    @Bean
    static Declarables outboxTopology() {
        return new Declarables(
                QueueBuilder.durable(QUEUE).quorum().deliveryLimit(5)
                        .deadLetterExchange("").deadLetterRoutingKey(DEAD).build(),
                QueueBuilder.durable(DEAD).quorum().build());
    }

    @Override
    public String id() {
        return "outbox";
    }

    @Override
    public Receipt execute(Command command) {
        var event = OrderCreated.create(command.keyOr(UUID.randomUUID().toString()), command.text());
        tx.executeWithoutResult(status -> {
            sql.update("INSERT INTO lab_orders (event_id, order_id, description) VALUES (?, ?, ?)",
                    event.eventId(), event.orderId(), event.description());
            sql.update("INSERT INTO lab_outbox (event_id, payload) VALUES (?, ?)",
                    event.eventId(), json.writeValueAsString(event));
        });
        return new Receipt(event.eventId(), "persistido", "El relay publicará el evento de la outbox");
    }

    @Scheduled(fixedDelay = 1000)
    void relay() {
        // Una transacción por evento. SKIP LOCKED permite que otro proceso avance con las filas libres.
        tx.executeWithoutResult(status -> {
            var pending = sql.query("""
                    SELECT event_id, payload FROM lab_outbox WHERE published_at IS NULL
                    ORDER BY created_at, event_id LIMIT 1 FOR UPDATE SKIP LOCKED
                    """, (row, index) -> new Pending(row.getObject("event_id", UUID.class), row.getString("payload")));
            if (pending.isEmpty()) {
                return;
            }
            var event = pending.getFirst();
            amqp.publish("", QUEUE, event.id(), event.payload(),
                    builder -> builder.setContentType(MessageProperties.CONTENT_TYPE_JSON).setType("order.created.v1"));
            sql.update("UPDATE lab_outbox SET published_at = CURRENT_TIMESTAMP WHERE event_id = ?", event.id());
        });
    }

    @RabbitListener(queues = QUEUE, containerFactory = "outboxListenerFactory")
    void consume(Message message) {
        OrderCreated event;
        try {
            event = json.readValue(message.getBody(), OrderCreated.class);
        } catch (JacksonException exception) {
            throw new AmqpRejectAndDontRequeueException("El JSON de outbox es inválido", exception);
        }
        if (event == null || event.eventId() == null || event.orderId() == null || event.version() != 1
                || !event.eventId().toString().equals(message.getMessageProperties().getMessageId())) {
            throw new AmqpRejectAndDontRequeueException("Identidad o versión del evento fuera de contrato");
        }
        // La marca de deduplicación y el efecto tienen el mismo commit. AUTO confirma después de retornar.
        boolean applied = Boolean.TRUE.equals(tx.execute(status -> {
            int inserted = sql.update("INSERT INTO lab_inbox (event_id) VALUES (?) ON CONFLICT DO NOTHING",
                    event.eventId());
            if (inserted == 1) {
                sql.update("INSERT INTO lab_order_projection (event_id, order_id) VALUES (?, ?)",
                        event.eventId(), event.orderId());
            }
            return inserted == 1;
        }));
        amqp.observe(id(), message, applied ? "proyección persistida" : "duplicado omitido");
    }

    @Bean
    static SimpleRabbitListenerContainerFactory outboxListenerFactory(ConnectionFactory connectionFactory,
            @Value("${lab.consumers}") boolean consumers) {
        var factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setAutoStartup(consumers);
        factory.setPrefetchCount(2);
        factory.setDefaultRequeueRejected(true);
        factory.setAdviceChain((MethodInterceptor) invocation -> {
            try {
                return invocation.proceed();
            } catch (DataAccessException exception) {
                // Pausa breve antes del requeue. La cola quorum limita las entregas y conserva los fallos en DLQ.
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
                throw exception;
            }
        });
        return factory;
    }

    private record Pending(UUID id, String payload) {}
}

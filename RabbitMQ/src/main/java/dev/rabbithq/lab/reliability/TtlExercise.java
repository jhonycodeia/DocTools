package dev.rabbithq.lab.reliability;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import java.util.UUID;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** x-message-ttl + expiration por mensaje. Una cola sin consumidor permite observar la expiración. */
@Configuration(proxyBeanMethods = false)
public class TtlExercise implements Exercise {
    private final AmqpSupport amqp;

    public TtlExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String WAIT = "lab.ttl.wait";
    private static final String DEAD = "lab.ttl.expired";

    @Bean
    Declarables ttlTopology() {
        return new Declarables(
                QueueBuilder.durable(WAIT).classic().ttl(5000)
                        .deadLetterExchange("").deadLetterRoutingKey(DEAD).build(),
                QueueBuilder.durable(DEAD).classic().build());
    }

    @Override
    public String id() {
        return "ttl";
    }

    @Override
    public Receipt execute(Command command) {
        long ttl = command.number() == null ? 750 : command.number();
        if (ttl < 1 || ttl > 30000) {
            throw new IllegalArgumentException("number debe contener un TTL de 1 a 30000 ms");
        }
        return amqp.publish("", WAIT, UUID.randomUUID(), command.text(),
                builder -> builder.setExpiration(Long.toString(ttl)));
    }

    @RabbitListener(queues = DEAD)
    void expired(Message message) {
        amqp.observe(id(), message, "x-death=" + message.getMessageProperties().getXDeathHeader());
    }
}

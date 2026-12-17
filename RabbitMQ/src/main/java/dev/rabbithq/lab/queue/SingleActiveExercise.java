package dev.rabbithq.lab.queue;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Con dos instancias del consumidor, RabbitMQ activa únicamente una por cola. */
@Configuration(proxyBeanMethods = false)
public class SingleActiveExercise implements Exercise {
    private final AmqpSupport amqp;

    public SingleActiveExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String QUEUE = "lab.single-active";

    @Bean
    Queue singleActiveQueue() {
        return QueueBuilder.durable(QUEUE).quorum().singleActiveConsumer().build();
    }

    @Override
    public String id() {
        return "single-active";
    }

    @Override
    public Receipt execute(Command command) {
        return amqp.publish("", QUEUE, command.text());
    }

    @RabbitListener(queues = QUEUE)
    void receive(Message message) {
        amqp.observe(id(), message, "consumidor activo");
    }
}

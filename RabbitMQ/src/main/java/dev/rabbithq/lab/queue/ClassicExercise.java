package dev.rabbithq.lab.queue;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Publicación al exchange por defecto. RabbitMQ enlaza cada cola a su propio nombre. */
@Configuration(proxyBeanMethods = false)
public class ClassicExercise implements Exercise {
    private final AmqpSupport amqp;

    public ClassicExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String QUEUE = "lab.classic";

    @Bean
    Queue classicQueue() {
        return QueueBuilder.durable(QUEUE).classic().build();
    }

    @Override
    public String id() {
        return "classic";
    }

    @Override
    public Receipt execute(Command command) {
        return amqp.publish("", QUEUE, command.text());
    }

    @RabbitListener(queues = QUEUE)
    void receive(Message message) {
        amqp.observe(id(), message, "ack automático de Spring después del retorno");
    }
}

package dev.rabbithq.lab.queue;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Una cola quorum usa Raft. En el broker local de un nodo su grupo tiene un único miembro. */
@Configuration(proxyBeanMethods = false)
public class QuorumExercise implements Exercise {
    private final AmqpSupport amqp;

    public QuorumExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String QUEUE = "lab.quorum";

    @Bean
    Queue quorumQueue() {
        return QueueBuilder.durable(QUEUE).quorum().build();
    }

    @Override
    public String id() {
        return "quorum";
    }

    @Override
    public Receipt execute(Command command) {
        return amqp.publish("", QUEUE, command.text());
    }

    @RabbitListener(queues = QUEUE)
    void receive(Message message) {
        amqp.observe(id(), message, "tarea recibida desde una cola quorum");
    }
}

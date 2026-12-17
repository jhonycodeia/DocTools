package dev.rabbithq.lab.queue;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import java.util.UUID;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Una cola clásica prioriza los mensajes que siguen listos, no los entregados al consumidor. */
@Configuration(proxyBeanMethods = false)
public class PriorityExercise implements Exercise {
    private final AmqpSupport amqp;

    public PriorityExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String QUEUE = "lab.priority";

    @Bean
    Queue priorityQueue() {
        return QueueBuilder.durable(QUEUE).classic().maxPriority(5).build();
    }

    @Override
    public String id() {
        return "priority";
    }

    @Override
    public Receipt execute(Command command) {
        long number = command.number() == null ? 0 : command.number();
        if (number < 0 || number > 5) {
            throw new IllegalArgumentException("number debe estar entre 0 y 5");
        }
        return amqp.publish("", QUEUE, UUID.randomUUID(), command.text(), b -> b.setPriority((int) number));
    }

    @RabbitListener(queues = QUEUE)
    void receive(Message message) {
        amqp.observe(id(), message, "prioridad=" + message.getMessageProperties().getPriority());
    }
}

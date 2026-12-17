package dev.rabbithq.lab.stream;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Consume una cola stream por AMQP 0-9-1 con prefetch y una posición inicial. */
@Configuration(proxyBeanMethods = false)
public class AmqpStreamExercise implements Exercise {
    private final AmqpSupport amqp;

    public AmqpStreamExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String STREAM = "lab.stream.amqp";

    @Bean
    Queue amqpStreamQueue() {
        return QueueBuilder.durable(STREAM).stream().withArgument("x-max-age", "7D").build();
    }

    @Override
    public String id() {
        return "stream-amqp";
    }

    @Override
    public Receipt execute(Command command) {
        return amqp.publish("", STREAM, command.text());
    }

    @RabbitListener(queues = STREAM, containerFactory = "streamAmqpListenerFactory")
    void receive(Message message) {
        amqp.observe(id(), message, "offset=" + message.getMessageProperties().getHeaders().get("x-stream-offset"));
    }
}

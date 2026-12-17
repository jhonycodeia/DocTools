package dev.rabbithq.lab.exchange;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Los patrones topic operan sobre segmentos separados por puntos. * acepta uno y # acepta cero o más. */
@Configuration(proxyBeanMethods = false)
public class TopicExercise implements Exercise {
    private final AmqpSupport amqp;

    public TopicExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String EXCHANGE = "lab.topic.exchange";
    private static final String CREATED = "lab.topic.created";
    private static final String ORDERS = "lab.topic.orders";

    @Bean
    Declarables topicTopology() {
        var exchange = new TopicExchange(EXCHANGE);
        var created = QueueBuilder.durable(CREATED).classic().build();
        var orders = QueueBuilder.durable(ORDERS).classic().build();
        return new Declarables(exchange, created, orders,
                BindingBuilder.bind(created).to(exchange).with("order.*.created"),
                BindingBuilder.bind(orders).to(exchange).with("order.#"));
    }

    @Override
    public String id() {
        return "topic";
    }

    @Override
    public Receipt execute(Command command) {
        return amqp.publish(EXCHANGE, command.keyOr("order.co.created"), command.text());
    }

    @RabbitListener(queues = {CREATED, ORDERS})
    void receive(Message message) {
        amqp.observe(id(), message, "routing key=" + message.getMessageProperties().getReceivedRoutingKey());
    }
}

package dev.rabbithq.lab.exchange;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Cada cola enlazada recibe su propia copia y cada grupo de consumidores procesa de forma independiente. */
@Configuration(proxyBeanMethods = false)
public class FanoutExercise implements Exercise {
    private final AmqpSupport amqp;

    public FanoutExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String EXCHANGE = "lab.fanout.exchange";
    private static final String AUDIT = "lab.fanout.audit";
    private static final String NOTIFICATIONS = "lab.fanout.notifications";

    @Bean
    Declarables fanoutTopology() {
        var exchange = new FanoutExchange(EXCHANGE);
        var audit = QueueBuilder.durable(AUDIT).classic().build();
        var notifications = QueueBuilder.durable(NOTIFICATIONS).classic().build();
        return new Declarables(exchange, audit, notifications,
                BindingBuilder.bind(audit).to(exchange), BindingBuilder.bind(notifications).to(exchange));
    }

    @Override
    public String id() {
        return "fanout";
    }

    @Override
    public Receipt execute(Command command) {
        return amqp.publish(EXCHANGE, "", command.text());
    }

    @RabbitListener(queues = {AUDIT, NOTIFICATIONS})
    void receive(Message message) {
        amqp.observe(id(), message, "routing key=" + message.getMessageProperties().getReceivedRoutingKey());
    }
}

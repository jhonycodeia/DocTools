package dev.rabbithq.lab.exchange;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** La routing key del mensaje debe coincidir de forma exacta con la binding key. */
@Configuration(proxyBeanMethods = false)
public class DirectExercise implements Exercise {
    private final AmqpSupport amqp;

    public DirectExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String EXCHANGE = "lab.direct.exchange";
    private static final String BILLING = "lab.direct.billing";
    private static final String SHIPPING = "lab.direct.shipping";

    @Bean
    Declarables directTopology() {
        var exchange = new DirectExchange(EXCHANGE);
        var billing = QueueBuilder.durable(BILLING).classic().build();
        var shipping = QueueBuilder.durable(SHIPPING).classic().build();
        return new Declarables(exchange, billing, shipping,
                BindingBuilder.bind(billing).to(exchange).with("billing"),
                BindingBuilder.bind(shipping).to(exchange).with("shipping"));
    }

    @Override
    public String id() {
        return "direct";
    }

    @Override
    public Receipt execute(Command command) {
        return amqp.publish(EXCHANGE, command.keyOr("billing"), command.text());
    }

    @RabbitListener(queues = {BILLING, SHIPPING})
    void receive(Message message) {
        amqp.observe(id(), message, "routing key=" + message.getMessageProperties().getReceivedRoutingKey());
    }
}

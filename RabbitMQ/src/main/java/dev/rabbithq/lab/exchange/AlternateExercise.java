package dev.rabbithq.lab.exchange;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** El exchange alterno recoge mensajes sin ruta en el exchange principal. */
@Configuration(proxyBeanMethods = false)
public class AlternateExercise implements Exercise {
    private final AmqpSupport amqp;

    public AlternateExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String EXCHANGE = "lab.alternate.exchange";
    private static final String FALLBACK_EXCHANGE = "lab.alternate.fallback";
    private static final String KNOWN = "lab.alternate.known";
    private static final String UNROUTED = "lab.alternate.unrouted";

    @Bean
    Declarables alternateTopology() {
        DirectExchange primary = ExchangeBuilder.directExchange(EXCHANGE)
                .alternate(FALLBACK_EXCHANGE).build();
        var fallback = new FanoutExchange(FALLBACK_EXCHANGE);
        var known = QueueBuilder.durable(KNOWN).classic().build();
        var unrouted = QueueBuilder.durable(UNROUTED).classic().build();
        return new Declarables(primary, fallback, known, unrouted,
                BindingBuilder.bind(known).to(primary).with("known"),
                BindingBuilder.bind(unrouted).to(fallback));
    }

    @Override
    public String id() {
        return "alternate";
    }

    @Override
    public Receipt execute(Command command) {
        return amqp.publish(EXCHANGE, command.keyOr("unknown"), command.text());
    }

    @RabbitListener(queues = {KNOWN, UNROUTED})
    void receive(Message message) {
        amqp.observe(id(), message, "routing key=" + message.getMessageProperties().getReceivedRoutingKey());
    }
}

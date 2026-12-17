package dev.rabbithq.lab.exchange;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.HeadersExchange;
import java.util.Map;
import java.util.UUID;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Un binding headers compara nombre, valor y tipo de sus encabezados. whereAll y whereAny configuran x-match. */
@Configuration(proxyBeanMethods = false)
public class HeadersExercise implements Exercise {
    private final AmqpSupport amqp;

    public HeadersExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String EXCHANGE = "lab.headers.exchange";
    private static final String ALL = "lab.headers.all";
    private static final String ANY = "lab.headers.any";
    private static final Map<String, Object> FILTER = Map.of("region", "co", "format", "json");

    @Bean
    Declarables headersTopology() {
        var exchange = new HeadersExchange(EXCHANGE);
        var all = QueueBuilder.durable(ALL).classic().build();
        var any = QueueBuilder.durable(ANY).classic().build();
        return new Declarables(exchange, all, any,
                BindingBuilder.bind(all).to(exchange).whereAll(FILTER).match(),
                BindingBuilder.bind(any).to(exchange).whereAny(FILTER).match());
    }

    @Override
    public String id() {
        return "headers";
    }

    @Override
    public Receipt execute(Command command) {
        return amqp.publish(EXCHANGE, "", UUID.randomUUID(), command.text(),
                builder -> builder.setHeader("region", command.keyOr("co"))
                        .setHeader("format", command.optionOr("json")));
    }

    @RabbitListener(queues = {ALL, ANY})
    void receive(Message message) {
        amqp.observe(id(), message, "routing key=" + message.getMessageProperties().getReceivedRoutingKey());
    }
}

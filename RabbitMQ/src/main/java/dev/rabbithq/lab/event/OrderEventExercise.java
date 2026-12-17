package dev.rabbithq.lab.event;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

/** Un hecho de negocio se propaga a dos proyecciones independientes mediante un exchange topic. */
@Configuration(proxyBeanMethods = false)
public class OrderEventExercise implements Exercise {
    private final AmqpSupport amqp;
    private final ObjectMapper json;

    public OrderEventExercise(AmqpSupport amqp,
            ObjectMapper json) {
        this.amqp = amqp;
        this.json = json;
    }

    private static final String EXCHANGE = "lab.events.exchange";
    private static final String KEY = "order.created.v1";
    private static final String FULFILLMENT = "lab.events.fulfillment";
    private static final String ANALYTICS = "lab.events.analytics";

    @Bean
    Declarables orderEventTopology() {
        var exchange = new TopicExchange(EXCHANGE);
        var fulfillment = QueueBuilder.durable(FULFILLMENT).quorum().build();
        var analytics = QueueBuilder.durable(ANALYTICS).classic().build();
        return new Declarables(exchange, fulfillment, analytics,
                BindingBuilder.bind(fulfillment).to(exchange).with(KEY),
                BindingBuilder.bind(analytics).to(exchange).with("order.#"));
    }

    @Override
    public String id() {
        return "order-event";
    }

    @Override
    public Receipt execute(Command command) {
        var event = OrderCreated.create(command.keyOr("order-001"), command.text());
        return amqp.publish(EXCHANGE, KEY, event.eventId(), json.writeValueAsString(event),
                builder -> builder.setContentType(MessageProperties.CONTENT_TYPE_JSON).setType(KEY));
    }

    @RabbitListener(queues = {FULFILLMENT, ANALYTICS})
    void project(Message message) {
        var event = json.readValue(message.getBody(), OrderCreated.class);
        if (event.version() != 1) {
            throw new IllegalArgumentException("Versión de evento incompatible: " + event.version());
        }
        amqp.observe(id(), message, "proyección de pedido=" + event.orderId());
    }
}

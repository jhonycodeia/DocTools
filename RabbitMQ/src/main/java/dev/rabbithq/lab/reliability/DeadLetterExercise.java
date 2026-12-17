package dev.rabbithq.lab.reliability;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Un rechazo terminal se enruta al DLX. El broker agrega x-death y su motivo. */
@Configuration(proxyBeanMethods = false)
public class DeadLetterExercise implements Exercise {
    private final AmqpSupport amqp;

    public DeadLetterExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String INPUT = "lab.dlx.input";
    private static final String EXCHANGE = "lab.dlx.exchange";
    private static final String DEAD = "lab.dlx.dead";

    @Bean
    Declarables deadLetterTopology() {
        var input = QueueBuilder.durable(INPUT).classic()
                .deadLetterExchange(EXCHANGE).deadLetterRoutingKey("rejected").build();
        var exchange = new DirectExchange(EXCHANGE);
        var dead = QueueBuilder.durable(DEAD).classic().build();
        return new Declarables(input, exchange, dead, BindingBuilder.bind(dead).to(exchange).with("rejected"));
    }

    @Override
    public String id() {
        return "dlx";
    }

    @Override
    public Receipt execute(Command command) {
        return amqp.publish("", INPUT, command.text());
    }

    @RabbitListener(queues = INPUT)
    void receive(Message message) {
        amqp.observe(id(), message, "fallo terminal simulado");
        throw new AmqpRejectAndDontRequeueException("Fallo terminal del ejercicio");
    }

    @RabbitListener(queues = DEAD)
    void inspect(Message message) {
        amqp.observe(id(), message, "x-death=" + message.getMessageProperties().getXDeathHeader());
    }
}

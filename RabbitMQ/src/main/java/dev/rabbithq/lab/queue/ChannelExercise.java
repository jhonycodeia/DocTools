package dev.rabbithq.lab.queue;

import com.rabbitmq.client.Channel;
import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** ACK y NACK manuales con el delivery tag del canal que entregó el mensaje. */
@Configuration(proxyBeanMethods = false)
public class ChannelExercise implements Exercise {
    private final AmqpSupport amqp;

    public ChannelExercise(AmqpSupport amqp) {
        this.amqp = amqp;
    }

    private static final String QUEUE = "lab.channel";

    @Bean
    Queue channelQueue() {
        return QueueBuilder.durable(QUEUE).classic().build();
    }

    @Override
    public String id() {
        return "channel";
    }

    @Override
    public Receipt execute(Command command) {
        return amqp.publish("", QUEUE, command.text());
    }

    @RabbitListener(queues = QUEUE, ackMode = "MANUAL")
    void receive(Message message, Channel channel) throws IOException {
        var properties = message.getMessageProperties();
        long deliveryTag = properties.getDeliveryTag();
        String channelInfo = "canal=" + channel.getChannelNumber() + ", deliveryTag=" + deliveryTag;
        if (new String(message.getBody(), StandardCharsets.UTF_8).equals("rechazar")) {
            amqp.observe(id(), message, "nack sin requeue; " + channelInfo);
            channel.basicNack(deliveryTag, false, false);
            return;
        }
        amqp.observe(id(), message, "ack manual; " + channelInfo);
        channel.basicAck(deliveryTag, false);
    }
}

package dev.rabbithq.lab.queue;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.rabbitmq.client.Channel;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;

class ChannelExerciseTest {
    private final Channel channel = mock(Channel.class);
    private final AmqpSupport amqp = mock(AmqpSupport.class);
    private final ChannelExercise exercise = new ChannelExercise(amqp);

    @Test
    void confirmaSoloElTagEntregadoEnEseCanal() throws Exception {
        when(channel.getChannelNumber()).thenReturn(7);
        var delivery = delivery("aplicar", 42);
        exercise.receive(delivery, channel);

        verify(channel).getChannelNumber();
        verify(channel).basicAck(42, false);
        verifyNoMoreInteractions(channel);
        verify(amqp).observe("channel", delivery, "ack manual; canal=7, deliveryTag=42");
    }

    @Test
    void rechazaLaEntregaIndividualSinReencolar() throws Exception {
        when(channel.getChannelNumber()).thenReturn(9);
        var delivery = delivery("rechazar", 8);
        exercise.receive(delivery, channel);

        verify(channel).getChannelNumber();
        verify(channel).basicNack(8, false, false);
        verifyNoMoreInteractions(channel);
        verify(amqp).observe("channel", delivery, "nack sin requeue; canal=9, deliveryTag=8");
    }

    private static Message delivery(String payload, long tag) {
        var message = MessageBuilder.withBody(payload.getBytes(StandardCharsets.UTF_8)).build();
        message.getMessageProperties().setDeliveryTag(tag);
        return message;
    }
}

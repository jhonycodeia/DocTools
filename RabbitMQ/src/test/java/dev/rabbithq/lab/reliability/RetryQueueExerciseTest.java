package dev.rabbithq.lab.reliability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.rabbitmq.client.Channel;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessageBuilder;

class RetryQueueExerciseTest {
    @Test
    void diferenciaFallosTransitoriosYTerminales() {
        assertThat(RetryQueueExercise.succeeds("transient", 0)).isFalse();
        assertThat(RetryQueueExercise.succeeds("transient", 1)).isTrue();
        assertThat(RetryQueueExercise.succeeds("permanent", RetryQueueExercise.MAX_RETRIES)).isFalse();
    }

    @Test
    void rechazaSinReencolarCuandoSeAgotaElPresupuesto() throws Exception {
        var channel = mock(Channel.class);
        var amqp = mock(AmqpSupport.class);
        var exercise = new RetryQueueExercise(amqp);
        var message = MessageBuilder.withBody(new byte[] {1})
                .setHeader("lab-mode", "permanent").setHeader("lab-attempt", RetryQueueExercise.MAX_RETRIES)
                .build();
        message.getMessageProperties().setDeliveryTag(42);
        exercise.receive(message, channel);

        verify(channel).basicNack(42, false, false);
        verify(amqp).observe("retry", message, "agotado en intento=2");
    }
}

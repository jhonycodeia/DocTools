package dev.rabbithq.lab.rabbit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import dev.rabbithq.lab.application.Journal;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class AmqpSupportTest {
    @Test
    void usaUnMensajePersistenteConIdentidadYEsperaConfirm() {
        var template = mock(RabbitTemplate.class);
        doAnswer(invocation -> {
            Message message = invocation.getArgument(2);
            assertThat(message.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
            assertThat(message.getMessageProperties().getMessageId()).isNotBlank();
            confirm(invocation.getArgument(3), true);
            return null;
        }).when(template).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        assertThat(new AmqpSupport(template, new Journal(1)).publish("", "lab.test", "hola").status())
                .isEqualTo("confirmado");
    }

    @Test
    void reconoceMandatoryReturnAunqueElConfirmSeaAck() {
        var template = mock(RabbitTemplate.class);
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.setReturned(new ReturnedMessage(invocation.getArgument(2), 312, "NO_ROUTE", "x", "bad"));
            confirm(correlation, true);
            return null;
        }).when(template).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        assertThatExceptionOfType(AmqpSupport.Unroutable.class)
                .isThrownBy(() -> new AmqpSupport(template, new Journal(1)).publish("x", "bad", "hola"));
    }

    @Test
    void propagaUnNackDelBroker() {
        var template = mock(RabbitTemplate.class);
        doAnswer(invocation -> {
            confirm(invocation.getArgument(3), false);
            return null;
        }).when(template).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> new AmqpSupport(template, new Journal(1)).publish("x", "k", "hola"))
                .withMessageContaining("rechazó");
    }

    private static void confirm(CorrelationData correlation, boolean ack) {
        correlation.getFuture().complete(new CorrelationData.Confirm(ack, ack ? null : "test"));
    }
}

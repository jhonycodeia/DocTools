package dev.rabbithq.lab.rabbit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.Return;
import com.rabbitmq.client.ReturnCallback;
import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.application.Journal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;

class AmqpConnectionsExerciseTest {
    private final ConnectionFactory client = mock(ConnectionFactory.class);
    private final Connection connection = mock(Connection.class);
    private final Channel publisher = mock(Channel.class);
    private final Channel topology = mock(Channel.class);
    private final Journal journal = new Journal(5);

    @Test
    void cierraElCanalDeTopologiaAntesDePublicarPorElOtro() throws Exception {
        var exercise = exercise();
        var receipt = exercise.execute(new Exercise.Command("pedido", null, null, null));

        var order = inOrder(client, connection, topology, publisher);
        order.verify(client).newConnection("lab-amqp-connections-" + receipt.id());
        order.verify(connection, times(2)).openChannel();
        order.verify(topology).queueDeclare("lab.amqp.connections", true, false, false,
                Map.of("x-queue-type", "classic"));
        order.verify(topology).close();
        order.verify(publisher).confirmSelect();
        order.verify(publisher).basicPublish(eq(""), eq("lab.amqp.connections"), eq(true),
                any(), eq("pedido".getBytes(StandardCharsets.UTF_8)));
        order.verify(publisher).waitForConfirmsOrDie(5000);
        order.verify(publisher).close();
        order.verify(connection).close();
        assertThat(receipt.status()).isEqualTo("confirmado");
        assertThat(journal.find("amqp-connections")).singleElement()
                .satisfies(entry -> assertThat(entry.detail()).contains("topología=2", "publicación=1", "heartbeat=30s"));
    }

    @Test
    void propagaLaDevolucionMandatoryYLiberaElCanalYLaConexion() throws Exception {
        var exercise = exercise();
        var callback = new AtomicReference<ReturnCallback>();
        doAnswer(invocation -> {
            callback.set(invocation.getArgument(0));
            return null;
        }).when(publisher).addReturnListener(any(ReturnCallback.class));
        doAnswer(invocation -> {
            callback.get().handle(new Return(312, "NO_ROUTE", "", "lab.amqp.connections",
                    invocation.getArgument(3), invocation.getArgument(4)));
            return null;
        }).when(publisher).basicPublish(eq(""), eq("lab.amqp.connections"), eq(true), any(), any());

        assertThatExceptionOfType(AmqpSupport.Unroutable.class)
                .isThrownBy(() -> exercise.execute(new Exercise.Command("pedido", null, null, null)));
        var order = inOrder(publisher, connection);
        order.verify(publisher).waitForConfirmsOrDie(5000);
        order.verify(publisher).close();
        order.verify(connection).close();
        assertThat(journal.find(null)).isEmpty();
    }

    private AmqpConnectionsExercise exercise() throws Exception {
        var spring = mock(CachingConnectionFactory.class);
        when(spring.getRabbitConnectionFactory()).thenReturn(client);
        when(client.newConnection(anyString())).thenReturn(connection);
        when(connection.openChannel()).thenReturn(Optional.of(publisher)).thenReturn(Optional.of(topology));
        when(connection.getHeartbeat()).thenReturn(30);
        when(publisher.getChannelNumber()).thenReturn(1);
        when(topology.getChannelNumber()).thenReturn(2);
        return new AmqpConnectionsExercise(spring, mock(AmqpSupport.class), journal);
    }
}

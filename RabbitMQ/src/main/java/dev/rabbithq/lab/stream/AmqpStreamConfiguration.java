package dev.rabbithq.lab.stream;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Se instala x-stream-offset como argumento de basic.consume para el adaptador AMQP. */
@Configuration(proxyBeanMethods = false)
public class AmqpStreamConfiguration {
    @Bean
    SimpleRabbitListenerContainerFactory streamAmqpListenerFactory(ConnectionFactory connectionFactory,
            @Value("${lab.consumers}") boolean consumers) {
        var factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setAutoStartup(consumers);
        factory.setPrefetchCount(20);
        factory.setDefaultRequeueRejected(false);
        factory.setContainerCustomizer(container -> container.setConsumerArguments(Map.of("x-stream-offset", "first")));
        return factory;
    }
}

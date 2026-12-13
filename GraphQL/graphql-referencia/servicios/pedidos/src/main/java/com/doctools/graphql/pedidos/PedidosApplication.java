package com.doctools.graphql.pedidos;

import com.doctools.graphql.plataforma.adaptador.configuracion.PlataformaGraphQlConfiguration;
import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Arranca el subgrafo Pedidos con controles GraphQL compartidos. */
@SpringBootApplication
@EnableScheduling
@Import(PlataformaGraphQlConfiguration.class)
public class PedidosApplication {

    public static void main(String[] args) {
        SpringApplication.run(PedidosApplication.class, args);
    }

    @Bean
    Clock pedidosClock() {
        return Clock.systemUTC();
    }
}

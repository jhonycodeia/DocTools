package com.doctools.graphql.pedidos.infraestructura;

import com.doctools.graphql.pedidos.aplicacion.ShippingQuoteService.ShippingProvider;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Configura un interruptor de circuito y límites estrictos de conexión y lectura HTTP. */
@Configuration(proxyBeanMethods = false)
public class ShippingConfiguration {

    @Bean
    CircuitBreaker shippingCircuitBreaker() {
        var options = CircuitBreakerConfig.custom()
                .slidingWindowSize(6)
                .minimumNumberOfCalls(4)
                .permittedNumberOfCallsInHalfOpenState(2)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(15))
                .build();
        return CircuitBreaker.of("cotizador-envios", options);
    }

    @Bean
    ShippingProvider shippingProvider(@Value("${pedidos.tarifas.base-url:}") String baseUrl) {
        if (baseUrl.isBlank()) {
            return weight -> 600 + (weight - 1) / 100 * 55;
        }

        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(500));
        factory.setReadTimeout(Duration.ofMillis(750));
        var client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        return weight -> {
            Quote response = client.get()
                    .uri(uri -> uri.path("/quotes").queryParam("weightGrams", weight).build())
                    .retrieve()
                    .body(Quote.class);
            if (response == null || response.cents() == null || response.cents() < 0) {
                throw new RestClientException("El proveedor devolvió una tarifa inválida.");
            }
            return response.cents();
        };
    }

    record Quote(Integer cents) {
    }
}

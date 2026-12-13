package com.doctools.graphql.pedidos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.doctools.graphql.pedidos.aplicacion.ShippingQuoteService;
import com.doctools.graphql.pedidos.aplicacion.ShippingQuoteService.ShippingProvider;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;

@ExtendWith(MockitoExtension.class)
class ShippingQuoteServiceTest {

    @Mock ShippingProvider provider;

    @Test
    void abreElCircuitoDespuesDeFallosYConservaLaRespuestaAnulable() {
        var breaker = CircuitBreaker.of("test", CircuitBreakerConfig.custom()
                .slidingWindowSize(2).minimumNumberOfCalls(2).failureRateThreshold(50).build());
        when(provider.quoteCents(850)).thenThrow(new ResourceAccessException("Timeout"));
        var service = new ShippingQuoteService(provider, breaker);

        assertThat(service.estimate(null)).isNull();
        assertThat(service.estimate(850)).isNull();
        assertThat(service.estimate(850)).isNull();
        assertThat(service.estimate(850)).isNull();

        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        verify(provider, times(2)).quoteCents(850);
    }
}

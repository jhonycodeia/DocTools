package com.doctools.graphql.pedidos.aplicacion;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

/** Protege las cotizaciones de un proveedor, con degradación a un campo anulable al fallar. */
@Service
public class ShippingQuoteService {

    private final ShippingProvider provider;
    private final CircuitBreaker breaker;

    public ShippingQuoteService(ShippingProvider provider, CircuitBreaker breaker) {
        this.provider = provider;
        this.breaker = breaker;
    }

    public Integer estimate(Integer weightGrams) {
        if (weightGrams == null) {
            return null;
        }
        try {
            return breaker.executeSupplier(() -> provider.quoteCents(weightGrams));
        }
        catch (CallNotPermittedException | RestClientException unavailable) {
            return null;
        }
    }

    /** Puerto de cotización. El adaptador local puede cambiarse por un proveedor HTTP. */
    public interface ShippingProvider {

        int quoteCents(int weightGrams);
    }
}

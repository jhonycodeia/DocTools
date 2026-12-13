package com.doctools.graphql.pedidos.infraestructura;

import com.doctools.graphql.pedidos.aplicacion.CheckoutClaimCache;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.CheckoutClaim;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;

/** Optimización opcional de claves exitosas. Una caída de Redis conserva la corrección en H2. */
@Configuration(proxyBeanMethods = false)
public class CheckoutCacheConfiguration {

    private static final Logger LOG = LoggerFactory.getLogger(CheckoutCacheConfiguration.class);

    @Bean
    @Profile("!redis")
    CheckoutClaimCache h2OnlyCheckoutCache() {
        return new CheckoutClaimCache() {
            @Override
            public Optional<CheckoutClaim> get(String customer, String key) {
                return Optional.empty();
            }

            @Override
            public void put(String customer, String key, CheckoutClaim claim) {
                // H2 conserva la clave y su resultado.
            }
        };
    }

    @Bean
    @Profile("redis")
    CheckoutClaimCache redisCheckoutCache(StringRedisTemplate redis) {
        return new RedisCheckoutCache(redis, "doctools:checkout:" + UUID.randomUUID() + ":");
    }

    record RedisCheckoutCache(StringRedisTemplate redis, String namespace) implements CheckoutClaimCache {

        @Override
        public Optional<CheckoutClaim> get(String customer, String key) {
            try {
                return Optional.ofNullable(redis.opsForValue().get(redisKey(customer, key)))
                        .filter(value -> value.length() > 65 && value.charAt(64) == ':')
                        .map(value -> new CheckoutClaim(value.substring(0, 64), value.substring(65)));
            }
            catch (DataAccessException unavailable) {
                LOG.debug("Caché de checkout Redis indisponible", unavailable);
                return Optional.empty();
            }
        }

        @Override
        public void put(String customer, String key, CheckoutClaim claim) {
            try {
                redis.opsForValue().set(redisKey(customer, key),
                        claim.requestHash() + ":" + claim.orderId(), Duration.ofMinutes(15));
            }
            catch (DataAccessException unavailable) {
                LOG.debug("Caché de checkout Redis indisponible", unavailable);
            }
        }

        private String redisKey(String customer, String key) {
            var encoder = Base64.getUrlEncoder().withoutPadding();
            return namespace + encoder.encodeToString(customer.getBytes(StandardCharsets.UTF_8))
                    + ":" + encoder.encodeToString(key.getBytes(StandardCharsets.UTF_8));
        }
    }
}

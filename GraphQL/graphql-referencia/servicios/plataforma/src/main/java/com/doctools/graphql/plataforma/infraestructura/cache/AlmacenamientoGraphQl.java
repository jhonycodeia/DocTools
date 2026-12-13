package com.doctools.graphql.plataforma.infraestructura.cache;

import com.doctools.graphql.plataforma.aplicacion.puerto.DocumentosAprendidos;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheManagerProxy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;

/** Conecta los puertos de frecuencia y caché a adaptadores locales o Redis. */
@Configuration(proxyBeanMethods = false)
@EnableCaching
public class AlmacenamientoGraphQl {

    private static final Duration TTL_DATOS = Duration.ofMinutes(5);

    /** Cache local acotada para APQ dinámico; los documentos confiables se cargan del despliegue. */
    @Bean
    DocumentosAprendidos documentosAprendidos() {
        return new CacheDocumentosAprendidos();
    }

    /** Mantiene la misma lista de cachés y caducidad en ambos perfiles. */
    @Bean
    @Profile("!redis")
    CacheManager cacheDatosLocal(List<CacheDatos> caches) {
        var manager = new CaffeineCacheManager();
        manager.setAllowNullValues(false);
        manager.setCaffeine(Caffeine.newBuilder().maximumSize(2_000).expireAfterWrite(TTL_DATOS));
        manager.setCacheNames(caches.stream().map(CacheDatos::nombre).toList());
        return new TransactionAwareCacheManagerProxy(manager);
    }

    /** Solo habilita cachés con tipo conocido y las sincroniza con transacciones Spring. */
    @Bean
    @Profile("redis")
    CacheManager cacheDatosCompartida(
            RedisConnectionFactory conexiones, ObjectMapper mapper, List<CacheDatos> caches,
            @Value("${spring.application.name:graphql}") String aplicacion) {
        var plantilla = RedisCacheConfiguration.defaultCacheConfig()
                .computePrefixWith(nombre -> "referencia:" + aplicacion + ":datos:v1:" + nombre + ":")
                .entryTtl(TTL_DATOS)
                .disableCachingNullValues();
        var manager = RedisCacheManager.builder(conexiones).disableCreateOnMissingCache().transactionAware();
        caches.forEach(cache -> manager.withCacheConfiguration(cache.nombre(), plantilla.serializeValuesWith(
                SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(mapper, cache.tipo())))));
        return manager.build();
    }
}

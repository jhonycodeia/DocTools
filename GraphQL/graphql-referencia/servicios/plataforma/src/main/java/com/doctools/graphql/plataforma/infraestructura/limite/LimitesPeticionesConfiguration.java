package com.doctools.graphql.plataforma.infraestructura.limite;

import com.doctools.graphql.plataforma.aplicacion.puerto.LimitePeticiones;
import com.doctools.graphql.plataforma.infraestructura.configuracion.PoliticaGraphQl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;

/** Selecciona el adaptador de cuotas según el perfil activo, sin mezclarlo con los cachés de datos. */
@Configuration(proxyBeanMethods = false)
public class LimitesPeticionesConfiguration {
    private static final Duration VENTANA = Duration.ofMinutes(1);

    @Bean
    @Profile("!redis")
    LimitePeticiones limitePeticionesLocal(PoliticaGraphQl politica) {
        return LimitesPeticiones.local(politica.peticionesPorMinuto(), VENTANA);
    }

    @Bean
    @Profile("redis")
    LimitePeticiones limitePeticionesRedis(StringRedisTemplate redis, PoliticaGraphQl politica,
            @Value("${spring.application.name:graphql}") String aplicacion) {
        return LimitesPeticiones.redis(redis, "referencia:" + aplicacion, politica.peticionesPorMinuto(), VENTANA);
    }
}

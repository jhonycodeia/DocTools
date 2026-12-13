package com.doctools.graphql.plataforma.infraestructura.limite;

import com.doctools.graphql.plataforma.aplicacion.puerto.LimitePeticiones;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Adaptadores técnicos de cuota: ventana local para desarrollo y contador atómico en Redis. */
public final class LimitesPeticiones {
    private LimitesPeticiones() { }

    /** Cuenta en memoria con caducidad desde la primera operación de la ventana. */
    public static LimitePeticiones local(int maximo, Duration ventana) {
        var contadores = Caffeine.newBuilder().maximumSize(10_000).expireAfterWrite(ventana)
                .<String, AtomicInteger>build();
        return identidad -> contadores.get(identidad, clave -> new AtomicInteger())
                .updateAndGet(actual -> Math.min(actual + 1, maximo + 1)) <= maximo;
    }

    /** Aplica incremento y caducidad como una operación atómica en Redis. */
    public static LimitePeticiones redis(StringRedisTemplate redis, String prefijo, int maximo, Duration ventana) {
        var script = new DefaultRedisScript<>("""
                local current = redis.call('GET', KEYS[1])
                if current and tonumber(current) >= tonumber(ARGV[1]) then return 0 end
                local next = redis.call('INCR', KEYS[1])
                if next == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[2]) end
                return 1
                """, Long.class);
        return identidad -> {
            String sufijo = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(identidad.getBytes(StandardCharsets.UTF_8));
            Long resultado = redis.execute(script, List.of(prefijo + ":rate:" + sufijo),
                    Integer.toString(maximo), Long.toString(ventana.toMillis()));
            return Long.valueOf(1L).equals(resultado);
        };
    }
}

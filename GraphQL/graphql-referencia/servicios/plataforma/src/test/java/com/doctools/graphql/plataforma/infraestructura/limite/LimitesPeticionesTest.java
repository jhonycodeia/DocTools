package com.doctools.graphql.plataforma.infraestructura.limite;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Comprueba los adaptadores locales y Redis sin exigir un servidor externo para las pruebas unitarias. */
class LimitesPeticionesTest {

    @Test
    void limiteLocalMantieneVentanasIndependientesPorUsuario() {
        var limite = LimitesPeticiones.local(2, Duration.ofMinutes(1));

        assertThat(limite.admitir("cliente")).isTrue();
        assertThat(limite.admitir("cliente")).isTrue();
        assertThat(limite.admitir("cliente")).isFalse();
        assertThat(limite.admitir("admin")).isTrue();
    }

    @Test
    void limiteRedisDelegaLaVentanaAtomicaAlScript() {
        var redis = mock(StringRedisTemplate.class);
        when(redis.execute(ArgumentMatchers.<RedisScript<Long>>any(), eq(List.of("test:rate:YQ")), eq("2"),
                eq("60000")))
                .thenReturn(1L, 0L);
        var limite = LimitesPeticiones.redis(redis, "test", 2, Duration.ofMinutes(1));

        assertThat(limite.admitir("a")).isTrue();
        assertThat(limite.admitir("a")).isFalse();
    }
}

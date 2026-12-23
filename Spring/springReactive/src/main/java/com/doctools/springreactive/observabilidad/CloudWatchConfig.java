package com.doctools.springreactive.observabilidad;

import io.micrometer.cloudwatch2.CloudWatchMeterRegistry;
import io.micrometer.core.instrument.Clock;
import io.micrometer.core.instrument.config.MeterFilter;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cloudwatch.CloudWatchAsyncClient;

/** El perfil cloudwatch activa la publicación periódica con las credenciales estándar del SDK. */
@Configuration(proxyBeanMethods = false)
@Profile("cloudwatch")
public class CloudWatchConfig {
    @Bean
    CloudWatchAsyncClient cloudWatchCliente(@Value("${lab.cloudwatch.region}") String region) {
        return CloudWatchAsyncClient.builder().region(Region.of(region)).build();
    }

    @Bean
    CloudWatchMeterRegistry cloudWatchRegistro(CloudWatchAsyncClient cliente,
                                               @Value("${lab.cloudwatch.namespace}") String namespace) {
        io.micrometer.cloudwatch2.CloudWatchConfig configuracion = new io.micrometer.cloudwatch2.CloudWatchConfig() {
            @Override
            public String get(String clave) {
                return null;
            }

            @Override
            public String namespace() {
                return namespace;
            }

            @Override
            public Duration step() {
                return Duration.ofMinutes(1);
            }
        };
        CloudWatchMeterRegistry registro = new CloudWatchMeterRegistry(configuracion, Clock.SYSTEM, cliente);
        registro.config().meterFilter(MeterFilter.denyUnless(id -> id.getName().startsWith("lab.")));
        return registro;
    }
}

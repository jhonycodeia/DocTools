package com.doctools.springreactive.mensajeria;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;

@Configuration(proxyBeanMethods = false)
@Profile("sqs")
public class SqsConfiguracion {
    @Bean
    SqsAsyncClient sqsCliente(@Value("${lab.sqs.region}") String region) {
        return SqsAsyncClient.builder()
                .region(Region.of(region))
                .overrideConfiguration(config -> config.apiCallTimeout(Duration.ofSeconds(3)))
                .build();
    }
}

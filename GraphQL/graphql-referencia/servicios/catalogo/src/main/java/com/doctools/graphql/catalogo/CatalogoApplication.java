package com.doctools.graphql.catalogo;

import java.time.Clock;

import com.doctools.graphql.plataforma.adaptador.configuracion.PlataformaGraphQlConfiguration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/** Arranque del subgrafo de catálogo y composición de sus adaptadores locales. */
@SpringBootApplication
@Import(PlataformaGraphQlConfiguration.class)
public class CatalogoApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogoApplication.class, args);
    }

    /** Establece UTC para comparar marcas temporales y permite un reloj fijo en pruebas. */
    @Bean
    Clock catalogClock() {
        return Clock.systemUTC();
    }
}

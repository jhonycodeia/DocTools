package com.doctools.ejercicios.catalogo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Subgrafo de la biblioteca que posee el catálogo y los autores. */
@SpringBootApplication
public class AplicacionCatalogo {
    public static void main(String[] args) {
        SpringApplication.run(AplicacionCatalogo.class, args);
    }
}

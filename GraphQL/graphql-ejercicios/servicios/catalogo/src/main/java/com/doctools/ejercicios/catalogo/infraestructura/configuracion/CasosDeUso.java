package com.doctools.ejercicios.catalogo.infraestructura.configuracion;

import com.doctools.ejercicios.catalogo.aplicacion.ConsultarCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.EditarCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.puerto.EscrituraCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.puerto.LecturaCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.puerto.PublicacionCambios;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Inyecta los adaptadores activos sin acoplar la aplicación a Spring. */
@Configuration(proxyBeanMethods = false)
class CasosDeUso {
    @Bean
    ConsultarCatalogo consultarCatalogo(LecturaCatalogo lectura) {
        return new ConsultarCatalogo(lectura);
    }

    @Bean
    EditarCatalogo editarCatalogo(LecturaCatalogo lectura, EscrituraCatalogo escritura, PublicacionCambios cambios) {
        return new EditarCatalogo(lectura, escritura, cambios);
    }
}

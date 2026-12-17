package com.doctools.ejercicios.catalogo.infraestructura.configuracion;

import com.doctools.ejercicios.catalogo.aplicacion.ConsultarCatalogo;
import com.doctools.ejercicios.catalogo.dominio.Autor;
import org.springframework.graphql.execution.BatchLoaderRegistry;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Variante explícita de DataLoader con caché aislada por petición. */
@Component
class CargadoresCatalogo {
    CargadoresCatalogo(BatchLoaderRegistry registro, ConsultarCatalogo catalogo) {
        registro.forTypePair(String.class, Autor.class).withName("autoresPorId")
                .withOptions(opciones -> opciones.setMaxBatchSize(20))
                .registerMappedBatchLoader((ids, entorno) -> Mono.fromSupplier(() -> catalogo.autores(ids)));
    }
}

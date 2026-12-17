package com.doctools.ejercicios.catalogo.infraestructura.eventos;

import com.doctools.ejercicios.catalogo.aplicacion.puerto.PublicacionCambios;
import com.doctools.ejercicios.catalogo.dominio.CambioLibro;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/** Emite cambios en vivo a los suscriptores conectados a esta instancia. */
@Component
public class CanalCambios implements PublicacionCambios {
    private final Sinks.Many<CambioLibro> cambios = Sinks.many().multicast().directBestEffort();

    @Override
    public synchronized void publicar(CambioLibro cambio) {
        // Una escritura válida también puede ocurrir sin ningún observador conectado.
        cambios.tryEmitNext(cambio);
    }

    public Flux<CambioLibro> observar(String id) {
        return cambios.asFlux().filter(cambio -> id == null || id.equals(cambio.libro().id()));
    }
}

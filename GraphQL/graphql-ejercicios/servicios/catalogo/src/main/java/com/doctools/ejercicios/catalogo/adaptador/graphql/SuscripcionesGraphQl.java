package com.doctools.ejercicios.catalogo.adaptador.graphql;

import com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo;
import com.doctools.ejercicios.catalogo.dominio.CambioLibro;
import com.doctools.ejercicios.catalogo.infraestructura.eventos.CanalCambios;
import java.time.Duration;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SubscriptionMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;

import static com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo.Codigo.ENTRADA_INVALIDA;

/** Spring convierte el Publisher en respuestas sucesivas para cada conexión. */
@Controller
public class SuscripcionesGraphQl {
    private final CanalCambios cambios;

    public SuscripcionesGraphQl(CanalCambios cambios) {
        this.cambios = cambios;
    }

    @SubscriptionMapping
    Flux<Integer> pulso(@Argument int cantidad) {
        if (cantidad < 1 || cantidad > 10) {
            throw new FalloCatalogo(ENTRADA_INVALIDA, "cantidad debe estar entre 1 y 10");
        }
        return Flux.range(1, cantidad).delayElements(Duration.ofMillis(150));
    }

    @SubscriptionMapping
    Flux<CambioLibro> libroCambiado(@Argument String id) {
        return cambios.observar(id);
    }
}

package com.doctools.springreactive.orquestacion;

import com.doctools.springreactive.orquestacion.ClienteDependencias.FallaDependencia;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.Exceptions;
import reactor.core.publisher.Mono;

@Service
public class OrquestacionService {
    private static final Logger LOG = LoggerFactory.getLogger(OrquestacionService.class);
    private final ClienteDependencias cliente;
    private final Counter recuperaciones;

    public OrquestacionService(ClienteDependencias cliente, MeterRegistry registro) {
        this.cliente = cliente;
        this.recuperaciones = registro.counter("lab.orquestacion.recuperaciones");
    }

    public Mono<Evaluacion> evaluar(Modo modo, boolean fallaInventario, boolean fallaPrecio) {
        Mono<DependenciasController.Dato> inventario = cliente.consultar("inventario", fallaInventario);
        Mono<DependenciasController.Dato> precio = cliente.consultar("precio", fallaPrecio);
        return switch (modo) {
            case ESTRICTO -> Mono.zip(inventario, precio, this::completo)
                    .onErrorResume(FallaDependencia.class, this::recuperar);
            case ESPERAR -> Mono.zipDelayError(inventario, precio)
                    .map(datos -> completo(datos.getT1(), datos.getT2()))
                    .onErrorMap(Exceptions::isMultiple, error -> new FallaDependencia("inventario y precio", error))
                    .onErrorResume(FallaDependencia.class, this::recuperar);
            case PARCIAL -> Mono.zip(resultado(inventario), resultado(precio)).map(datos -> {
                List<Resultado> resultados = List.of(datos.getT1(), datos.getT2());
                return new Evaluacion(resultados.stream().allMatch(Resultado::ok) ? "completo" : "parcial", resultados);
            });
        };
    }

    private Mono<Resultado> resultado(Mono<DependenciasController.Dato> llamada) {
        return llamada.map(this::exito)
                .onErrorResume(FallaDependencia.class, error -> Mono.fromSupplier(() -> {
                    registrarRecuperacion(error);
                    return fallo(error);
                }));
    }

    private Mono<Evaluacion> recuperar(FallaDependencia error) {
        return Mono.fromSupplier(() -> {
            registrarRecuperacion(error);
            return new Evaluacion("no_disponible", List.of(fallo(error)));
        });
    }

    private void registrarRecuperacion(FallaDependencia error) {
        recuperaciones.increment();
        LOG.warn("Se ejecutó la recuperación para {}", error.servicio());
    }

    private Evaluacion completo(DependenciasController.Dato inventario, DependenciasController.Dato precio) {
        return new Evaluacion("completo", List.of(exito(inventario), exito(precio)));
    }

    private Resultado exito(DependenciasController.Dato dato) {
        return new Resultado(dato.servicio(), true, dato.valor(), null);
    }

    private Resultado fallo(FallaDependencia error) {
        return new Resultado(error.servicio(), false, null, error.getMessage());
    }

    public enum Modo {
        ESTRICTO, PARCIAL, ESPERAR
    }

    public record Evaluacion(String estado, List<Resultado> resultados) {
    }

    public record Resultado(String servicio, boolean ok, Integer valor, String error) {
    }
}

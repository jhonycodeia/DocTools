package com.doctools.springreactive.persistencia;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class ProductoService {
    private final ProductoRepository repositorio;

    public ProductoService(ProductoRepository repositorio) {
        this.repositorio = repositorio;
    }

    public Flux<Producto> listar() {
        return repositorio.findAllByOrderByIdAsc();
    }

    public Mono<Producto> buscar(long id) {
        return repositorio.findById(id).switchIfEmpty(Mono.error(() -> noExiste(id)));
    }

    public Mono<Producto> crear(ProductoSolicitud solicitud) {
        return repositorio.save(new Producto(null, solicitud.nombre().trim(), solicitud.precio()));
    }

    @Transactional
    public Mono<List<Producto>> crearLote(List<ProductoSolicitud> solicitudes) {
        // Las escrituras usan una sola conexión transaccional y se suscriben en orden.
        return Flux.fromIterable(solicitudes).concatMap(this::crear).collectList();
    }

    @Transactional
    public Mono<Producto> modificar(long id, ProductoSolicitud solicitud) {
        return repositorio.modificar(id, solicitud.nombre().trim(), solicitud.precio())
                .filter(filas -> filas > 0)
                .switchIfEmpty(Mono.error(() -> noExiste(id)))
                .then(Mono.defer(() -> buscar(id)));
    }

    public Mono<Void> borrar(long id) {
        return repositorio.borrar(id).filter(filas -> filas > 0)
                .switchIfEmpty(Mono.error(() -> noExiste(id)))
                .then();
    }

    private ResponseStatusException noExiste(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto " + id + " desconocido");
    }
}

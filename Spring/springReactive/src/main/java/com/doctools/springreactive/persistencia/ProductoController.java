package com.doctools.springreactive.persistencia;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {
    private final ProductoService productos;

    public ProductoController(ProductoService productos) {
        this.productos = productos;
    }

    @GetMapping
    public Flux<Producto> listar() {
        return productos.listar();
    }

    @GetMapping("/{id}")
    public Mono<Producto> buscar(@PathVariable long id) {
        return productos.buscar(id);
    }

    @PostMapping
    public Mono<ResponseEntity<Producto>> crear(@Valid @RequestBody ProductoSolicitud solicitud) {
        return productos.crear(solicitud)
                .map(producto -> ResponseEntity.created(URI.create("/api/productos/" + producto.id())).body(producto));
    }

    @PostMapping("/lote")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<List<Producto>> crearLote(@Valid @RequestBody Lote lote) {
        return productos.crearLote(lote.productos());
    }

    @PutMapping("/{id}")
    public Mono<Producto> modificar(@PathVariable long id, @Valid @RequestBody ProductoSolicitud solicitud) {
        return productos.modificar(id, solicitud);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> borrar(@PathVariable long id) {
        return productos.borrar(id);
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ProblemDetail manejarDuplicado() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "El nombre del producto ya existe");
    }

    public record Lote(@NotEmpty @Size(max = 20) List<@NotNull @Valid ProductoSolicitud> productos) {
    }
}

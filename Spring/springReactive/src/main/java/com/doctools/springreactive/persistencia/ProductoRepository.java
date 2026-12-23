package com.doctools.springreactive.persistencia;

import java.math.BigDecimal;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ProductoRepository extends ReactiveCrudRepository<Producto, Long> {
    Flux<Producto> findAllByOrderByIdAsc();

    @Modifying
    @Query("UPDATE lab_producto SET nombre = :nombre, precio = :precio WHERE id = :id")
    Mono<Integer> modificar(long id, String nombre, BigDecimal precio);

    @Modifying
    @Query("DELETE FROM lab_producto WHERE id = :id")
    Mono<Integer> borrar(long id);
}

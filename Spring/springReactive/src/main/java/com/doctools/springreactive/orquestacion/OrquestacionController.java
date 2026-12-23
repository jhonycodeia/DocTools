package com.doctools.springreactive.orquestacion;

import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/orquestacion")
public class OrquestacionController {
    private final OrquestacionService orquestacion;

    public OrquestacionController(OrquestacionService orquestacion) {
        this.orquestacion = orquestacion;
    }

    @GetMapping("/{modo}")
    public Mono<ResponseEntity<OrquestacionService.Evaluacion>> evaluar(
            @PathVariable String modo,
            @RequestParam(defaultValue = "false") boolean fallaInventario,
            @RequestParam(defaultValue = "false") boolean fallaPrecio) {
        OrquestacionService.Modo estrategia;
        try {
            estrategia = OrquestacionService.Modo.valueOf(modo.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException error) {
            return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Modo desconocido"));
        }
        return orquestacion.evaluar(estrategia, fallaInventario, fallaPrecio)
                .map(datos -> ResponseEntity.status(datos.estado().equals("no_disponible")
                        ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.OK).body(datos));
    }
}

package com.doctools.springreactive.mensajeria;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EventoSolicitud(@NotNull TipoEvento tipo, @NotBlank @Size(max = 100) String referencia) {
    public enum TipoEvento {
        PRODUCTO_CREADO, PRODUCTO_ACTUALIZADO
    }
}

package com.doctools.springreactive.persistencia;

import java.math.BigDecimal;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("lab_producto")
public record Producto(@Id @Column("id") Long id,
                       @Column("nombre") String nombre,
                       @Column("precio") BigDecimal precio) {
}

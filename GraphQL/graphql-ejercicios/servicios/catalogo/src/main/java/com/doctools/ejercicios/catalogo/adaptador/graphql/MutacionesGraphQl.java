package com.doctools.ejercicios.catalogo.adaptador.graphql;

import com.doctools.ejercicios.catalogo.aplicacion.EditarCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo;
import com.doctools.ejercicios.catalogo.dominio.Genero;
import com.doctools.ejercicios.catalogo.dominio.Libro;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.graphql.data.ArgumentValue;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

import static com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo.Codigo.ENTRADA_INVALIDA;

/** La validación del contrato y la autorización viven en la frontera GraphQL. */
@Controller
public class MutacionesGraphQl {
    private final EditarCatalogo catalogo;

    public MutacionesGraphQl(EditarCatalogo catalogo) {
        this.catalogo = catalogo;
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Libro registrarLibro(@Argument @Valid NuevoLibro entrada) {
        return catalogo.alta(new EditarCatalogo.Alta(entrada.isbn(), entrada.titulo(),
                entrada.sinopsis(), entrada.genero(), entrada.publicado(), entrada.autorId()));
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Libro editarLibro(@Argument @Valid ParcheLibro entrada) {
        if (entrada.titulo() != null && entrada.titulo().isBlank()) {
            throw new FalloCatalogo(ENTRADA_INVALIDA, "El título no puede quedar vacío");
        }
        String sinopsis = entrada.sinopsis().value();
        if (sinopsis != null && sinopsis.length() > 500) {
            throw new FalloCatalogo(ENTRADA_INVALIDA, "La sinopsis admite hasta 500 caracteres");
        }
        return catalogo.editar(new EditarCatalogo.Parche(entrada.id(), entrada.versionEsperada(),
                entrada.titulo(), !entrada.sinopsis().isOmitted(), sinopsis));
    }

    public record NuevoLibro(@Pattern(regexp = "[0-9]{13}") String isbn,
                             @NotBlank @Size(max = 120) String titulo, @Size(max = 500) String sinopsis,
                             Genero genero, LocalDate publicado, @NotBlank String autorId) {}

    public record ParcheLibro(@NotBlank String id, @PositiveOrZero int versionEsperada,
                              @Size(max = 120) String titulo, ArgumentValue<String> sinopsis) {}
}

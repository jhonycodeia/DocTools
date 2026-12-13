package dev.junitguia.spring;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/libros")
public class LibrosController {
    private final CatalogoLibros catalogo;

    public LibrosController(CatalogoLibros catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping("/{isbn}")
    public ResponseEntity<LibroDto> buscar(@PathVariable String isbn) {
        return ResponseEntity.of(catalogo.buscar(isbn));
    }
}

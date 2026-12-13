package dev.junitguia.spring;

import java.util.Optional;

import org.springframework.stereotype.Service;

@Service
public class CatalogoLibros {
    private final LibroRepositorio repositorio;

    public CatalogoLibros(LibroRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    public Optional<LibroDto> buscar(String isbn) {
        return repositorio.findByIsbn(isbn).map(libro -> new LibroDto(libro.getIsbn(), libro.getTitulo()));
    }
}

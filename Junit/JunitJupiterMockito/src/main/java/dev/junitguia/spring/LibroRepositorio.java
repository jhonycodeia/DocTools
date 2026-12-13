package dev.junitguia.spring;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LibroRepositorio extends JpaRepository<Libro, Long> {
    Optional<Libro> findByIsbn(String isbn);
}

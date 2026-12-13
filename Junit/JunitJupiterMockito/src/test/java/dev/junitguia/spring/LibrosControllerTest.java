package dev.junitguia.spring;

import java.util.Optional;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("spring")
@WebMvcTest(LibrosController.class)
class LibrosControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean CatalogoLibros catalogo;

    /** Verifica estado, JSON y argumento recibido por el bean reemplazado en el contexto MVC. */
    @Test
    void devuelveElLibroComoJson() throws Exception {
        when(catalogo.buscar("123")).thenReturn(Optional.of(new LibroDto("123", "Java")));

        mvc.perform(get("/libros/{isbn}", "123"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.isbn", is("123")))
                .andExpect(jsonPath("$.titulo", is("Java")))
                .andExpect(content().json("""
                        {"isbn":"123","titulo":"Java"}
                        """));
        verify(catalogo).buscar("123");
    }

    /** Comprueba que el controlador responde 404 cuando el catálogo devuelve un Optional vacío. */
    @Test
    void devuelve404SiNoExiste() throws Exception {
        when(catalogo.buscar("desconocido")).thenReturn(Optional.empty());

        mvc.perform(get("/libros/{isbn}", "desconocido")).andExpect(status().isNotFound());
    }
}

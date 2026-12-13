package dev.junitguia.spring;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("spring")
@JsonTest
class LibroJsonTest {
    @Autowired JacksonTester<LibroDto> json;

    /** Verifica los nombres de las propiedades JSON generadas para el record. */
    @Test
    void serializaElLibro() throws Exception {
        var contenido = json.write(new LibroDto("123", "Java"));

        assertThat(contenido).extractingJsonPathStringValue("$.isbn").isEqualTo("123");
        assertThat(contenido).extractingJsonPathStringValue("$.titulo").isEqualTo("Java");
    }

    /** Deserializa una muestra JSON y compara el record resultante por valor. */
    @Test
    void deserializaElLibro() throws Exception {
        assertThat(json.parseObject("{\"isbn\":\"123\",\"titulo\":\"Java\"}"))
                .isEqualTo(new LibroDto("123", "Java"));
    }
}

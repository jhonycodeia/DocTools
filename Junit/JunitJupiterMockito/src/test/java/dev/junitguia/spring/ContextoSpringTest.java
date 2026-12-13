package dev.junitguia.spring;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.context.junit.jupiter.EnabledIf;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("spring")
@SpringJUnitConfig(ContextoSpringTest.Configuracion.class)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@ActiveProfiles("laboratorio")
@TestPropertySource(properties = "catalogo.nombre=Biblioteca de pruebas")
@RecordApplicationEvents
class ContextoSpringTest {
    private static final Instant INSTANTE = Instant.parse("2026-01-01T00:00:00Z");

    private final Environment entorno;
    private final ApplicationEventPublisher eventos;

    @MockitoBean(enforceOverride = true) LibroRepositorio repositorio;
    @MockitoSpyBean CatalogoLibros catalogo;
    @TestBean(methodName = "relojFijo") Clock reloj;

    ContextoSpringTest(Environment entorno, ApplicationEventPublisher eventos) {
        this.entorno = entorno;
        this.eventos = eventos;
    }

    @DynamicPropertySource
    static void registrarPropiedades(DynamicPropertyRegistry propiedades) {
        propiedades.add("catalogo.edicion", () -> "2026");
    }

    static Clock relojFijo() {
        return Clock.fixed(INSTANTE, ZoneOffset.UTC);
    }

    /** Comprueba perfiles y propiedades en un ApplicationContext pequeño, sin arrancar el servidor. */
    @Test
    @EnabledIf(expression = "#{environment.matchesProfiles('laboratorio')}", loadContext = true)
    void leePropiedadesYUnBeanFijo() {
        assertEquals("Biblioteca de pruebas", entorno.getRequiredProperty("catalogo.nombre"));
        assertEquals("2026", entorno.getRequiredProperty("catalogo.edicion"));
        assertEquals(INSTANTE, reloj.instant());
    }

    /** Sustituye el repositorio y espía el catálogo real, verificando las llamadas a ambos beans. */
    @Test
    void compruebaLaColaboracionEnElContexto() {
        when(repositorio.findByIsbn("1")).thenReturn(Optional.of(new Libro("1", "Spring")));

        assertEquals(Optional.of(new LibroDto("1", "Spring")), catalogo.buscar("1"));
        verify(catalogo).buscar("1");
        verify(repositorio).findByIsbn("1");
    }

    /** Registra los eventos publicados durante el método y permite consultar su payload por tipo. */
    @Test
    void observaLosEventosDeAplicacion(ApplicationEvents registro) {
        eventos.publishEvent(new LibroDto("2", "Eventos"));

        assertEquals(1, registro.stream(LibroDto.class).filter(libro -> libro.isbn().equals("2")).count());
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Configuracion {
        @Bean
        Clock reloj() {
            return Clock.systemUTC();
        }

        @Bean
        LibroRepositorio repositorio() {
            return mock(LibroRepositorio.class);
        }

        @Bean
        CatalogoLibros catalogo(LibroRepositorio repositorio) {
            return new CatalogoLibros(repositorio);
        }
    }
}

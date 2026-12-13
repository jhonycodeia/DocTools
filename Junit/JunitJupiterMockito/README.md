# JUnit Jupiter y Mockito en Java 25

Usa esta guía para localizar una anotación, recordar cuándo conviene usarla y abrir una prueba que puedes ejecutar y modificar. El comentario encima de cada prueba explica qué comportamiento verifica.

| Herramienta | Versión | Uso |
| --- | --- | --- |
| Java | 25 | Compilación y ejecución |
| Spring Boot | 4.2.0 | Sitúa los ejemplos de integración y administra las dependencias |
| Spring Framework | 7.1.0 | TestContext, MVC y clientes de prueba |
| JUnit Jupiter y Platform | 6.1.3 | Anotaciones, motor, extensiones, suites y ejecución |
| Mockito | 5.25.0 | Dobles, stubbing, verificaciones y extensión de Jupiter |
| Maven Wrapper / Maven | 3.3.4 / 3.10.3 | Compilación y ejecución reproducibles |
| JaCoCo | 0.8.16 | Informe de cobertura de las clases de ejemplo |

Spring Boot fija las versiones de Spring Framework y JUnit. La propiedad `mockito.version` actualiza juntos `mockito-core` y `mockito-junit-jupiter`. [Versiones de Spring Boot](https://docs.spring.io/spring-boot/appendix/dependency-versions/coordinates.html) · [Javadoc de JUnit](https://docs.junit.org/6.1.3/api/) · [Mockito 5.25.0](https://github.com/mockito/mockito/releases/tag/v5.25.0)

## Ejecutar

Abre una consola dentro de esta carpeta. Si el equipo tiene varios JDK, comprueba la versión que ve Maven con `mvnw -v`. En la primera ejecución, el wrapper descarga Maven y las dependencias de Maven Central. Las pruebas usan memoria, archivos temporales y un servidor local para el ejemplo HTTP.

```powershell
java -version
.\mvnw.cmd -v
.\mvnw.cmd clean verify
```

```bash
java -version
sh ./mvnw -v
sh ./mvnw clean verify
```

| Quiero ejecutar | PowerShell |
| --- | --- |
| Pruebas `*Test` (Surefire) | `.\mvnw.cmd test` |
| Una clase de pruebas | `.\mvnw.cmd test '-Dtest=LibrosControllerTest'` |
| Un método concreto | `.\mvnw.cmd test '-Dtest=LibrosControllerTest#devuelve404SiNoExiste'` |
| Pruebas con `@Tag("spring")` | `.\mvnw.cmd test '-Dgroups=spring'` |
| Integración HTTP `*IT` (Failsafe) | `.\mvnw.cmd verify '-Dit.test=CatalogoHttpIT'` |
| Suite de Platform | `.\mvnw.cmd test '-Dtest=SuiteDeCatalogoTest'` |
| Versiones resueltas | `.\mvnw.cmd dependency:tree '-Dincludes=org.junit.jupiter:*,org.junit.platform:*,org.mockito:*,org.springframework:*'` |

`verify` ejecuta primero `*Test` y luego `*IT`. Los informes XML y de texto quedan en `target/surefire-reports/` y `target/failsafe-reports/`. Abre `target/site/jacoco/index.html` para consultar la cobertura. Usa `clean verify` para generar los informes desde cero.

Maven configura Mockito como `-javaagent` en la JVM de pruebas. En el IDE, delegar la ejecución a Maven aplica la misma configuración. Para lanzar una prueba Mockito directamente desde el IDE, agrega a sus opciones de JVM `-javaagent:/ruta/al/mockito-core-5.25.0.jar`. El ejemplo que suprime un inicializador requiere también `-Dmockito.suppress.clinit=dev.junitguia.mockito.InicializadorEstaticoFixture` desde el arranque.

## Encontrar el ejemplo adecuado

| Si quieres probar… | Usa… | Capítulo |
| --- | --- | --- |
| Un resultado, una excepción o una precondición | `@Test`, `assertEquals`, `assertThrows`, `assumeTrue` | [JUnit Jupiter](docs/01-junit-jupiter.md) |
| La misma regla con varios datos | `@ParameterizedTest`, `@CsvSource`, `@MethodSource`, `@ParameterizedClass` | [JUnit Jupiter](docs/01-junit-jupiter.md) |
| Un ciclo de vida, agrupación o fixture compartido | `@BeforeEach`, `@AfterEach`, `@Nested`, `@TestInstance`, `@TempDir` | [JUnit Jupiter](docs/01-junit-jupiter.md) |
| Generación de pruebas o reutilización de infraestructura | `@TestFactory`, `@TestTemplate`, `@ExtendWith`, `@RegisterExtension` | [JUnit Jupiter](docs/01-junit-jupiter.md) |
| Descubrimiento, una suite o eventos de ejecución | `@Suite`, `Launcher`, `EngineTestKit` | [JUnit Platform](docs/02-junit-platform.md) |
| Una clase aislada y sus colaboradores | `@ExtendWith(MockitoExtension.class)`, `@Mock`, `when` y `verify` | [Mockito](docs/03-mockito.md) |
| Un argumento real enviado por el servicio | `ArgumentCaptor`, `@Captor` o `argThat` | [Mockito](docs/03-mockito.md) |
| Un colaborador `final`, un método estático o una construcción con `new` | Mock inline, `mockStatic`, `spyStatic`, `mockConstruction` | [Mockito](docs/03-mockito.md) |
| El efecto de un método privado | Prueba la API pública que lo invoca. La guía también muestra reflexión como ejercicio | [Mockito](docs/03-mockito.md) |
| Un controlador, persistencia, JSON o cliente REST | `@WebMvcTest`, `@DataJpaTest`, `@JsonTest`, `@RestClientTest` | [Spring](docs/04-spring.md) |
| Una petición HTTP que recorra la aplicación | `@SpringBootTest(RANDOM_PORT)` y `RestTestClient` | [Spring](docs/04-spring.md) |
| Traslados de saldo, búsqueda de exámenes y equivalencias de reglas de JUnit 4 | Casos ejecutables de dominio y tabla de migración | [Ejercicios migrados](docs/05-ejercicios-migrados.md) |

## Plantilla para empezar

```java
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultaTest {
    interface Repositorio {
        Optional<String> buscar(long id);
    }

    record Consulta(Repositorio repositorio) {
        String titulo(long id) {
            return repositorio.buscar(id)
                    .map(titulo -> titulo.toUpperCase(Locale.ROOT))
                    .orElseThrow();
        }
    }

    @Mock Repositorio repositorio;

    /** Comprueba que la consulta transforma el título devuelto por el repositorio. */
    @Test
    void consultaElTitulo() {
        when(repositorio.buscar(7L)).thenReturn(Optional.of("Jupiter"));

        String titulo = new Consulta(repositorio).titulo(7L);

        assertEquals("JUPITER", titulo);
        verify(repositorio).buscar(7L);
    }
}
```

Revisa [ServicioExamenesTest](src/test/java/dev/junitguia/dominio/examen/ServicioExamenesTest.java) para un ejercicio de servicio completo y [ContextoSpringTest](src/test/java/dev/junitguia/spring/ContextoSpringTest.java) para ver cómo cambia al probar beans administrados por Spring.

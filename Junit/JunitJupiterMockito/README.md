# JUnit Jupiter y Mockito en Java 25

Este módulo reúne ejemplos ejecutables de JUnit Jupiter, JUnit Platform, Mockito y Spring Boot. El código de los ejercicios está en [src/main/java](src/main/java/). Las pruebas comentadas están en [src/test/java](src/test/java/).

## Preparar y ejecutar

Instala un **JDK 25** y abre una terminal en `JunitJupiterMockito`, junto al `pom.xml`. El wrapper usa la distribución de Maven fijada por el proyecto y la descarga en la primera ejecución. Esa descarga y la resolución inicial de dependencias requieren acceso a los repositorios de Maven. Las pruebas usan H2 en memoria, archivos temporales y servidores HTTP locales según el ejemplo.

Comprueba que la salida de `mvnw -v` muestre Java 25. El wrapper puede usar el JDK de `JAVA_HOME` aunque `java -version` muestre otro en el `PATH`.

```powershell
.\mvnw.cmd -v
.\mvnw.cmd clean verify
```

```bash
sh ./mvnw -v
sh ./mvnw clean verify
```

### Elegir qué ejecutar

| Tarea | PowerShell |
| --- | --- |
| Compilar producción y pruebas | `.\mvnw.cmd test-compile` |
| Pruebas `*Test` (Surefire) | `.\mvnw.cmd test` |
| Una clase de pruebas | `.\mvnw.cmd test '-Dtest=LibrosControllerTest'` |
| Un método concreto | `.\mvnw.cmd test '-Dtest=LibrosControllerTest#devuelve404SiNoExiste'` |
| Pruebas con `@Tag("spring")` | `.\mvnw.cmd test '-Dgroups=spring'` |
| Pruebas unitarias y la integración HTTP `CatalogoHttpIT` | `.\mvnw.cmd verify '-Dit.test=CatalogoHttpIT'` |
| Suite de Platform | `.\mvnw.cmd test '-Dtest=SuiteDeCatalogoTest'` |
| Versiones resueltas | `.\mvnw.cmd dependency:tree '-Dincludes=org.junit.jupiter:*,org.junit.platform:*,org.mockito:*,org.springframework:*'` |

En Linux y macOS, usa `sh ./mvnw` en los mismos comandos.

### Consultar resultados

`clean verify` elimina los resultados anteriores, compila, ejecuta las pruebas `*Test`, empaqueta el módulo y ejecuta las pruebas de integración `*IT`. El nombre del complemento Maven en la salida indica qué fase produjo el resultado.

| Resultado | Ubicación |
| --- | --- |
| Pruebas unitarias (Surefire) | `target/surefire-reports/` |
| Pruebas de integración (Failsafe) | `target/failsafe-reports/` |
| Cobertura de JaCoCo | `target/site/jacoco/index.html` |

### Ejecutar desde el IDE

En IntelliJ IDEA, abre `JunitJupiterMockito/pom.xml` como proyecto Maven. Selecciona el JDK 25 para el proyecto y para el ejecutor de Maven. Al ejecutar las pruebas con Maven, se aplica la configuración de agentes del proyecto.

Si el IDE lanza las pruebas Mockito directamente, agrega `-javaagent:/ruta/al/mockito-core-5.25.0.jar` a las opciones de la JVM. Para la prueba que suprime un inicializador estático, añade también `-Dmockito.suppress.clinit=dev.junitguia.mockito.InicializadorEstaticoFixture`.

## Versiones

| Herramienta | Versión | Uso |
| --- | --- | --- |
| Java | 25 | Compilación y ejecución |
| Spring Boot | 4.2.0 | Autoconfiguración y gestión de dependencias |
| Spring Framework | 7.1.0 | TestContext, MVC y clientes de prueba |
| JUnit Jupiter y Platform | 6.1.3 | Anotaciones, motor, extensiones, suites y ejecución |
| Mockito | 5.25.0 | Dobles, stubbing, verificaciones y extensión de Jupiter |
| Maven Wrapper / Maven | 3.3.4 / 3.10.3 | Compilación y ejecución reproducibles |
| JaCoCo | 0.8.16 | Informe de cobertura de las clases de ejemplo |

Spring Boot administra las versiones de Spring Framework y JUnit. La propiedad `mockito.version` fija la versión de `mockito-core` y `mockito-junit-jupiter`. [POM](pom.xml) · [Configuración del Maven Wrapper](.mvn/wrapper/maven-wrapper.properties) · [Javadoc de JUnit](https://docs.junit.org/6.1.3/api/) · [Mockito 5.25.0](https://github.com/mockito/mockito/releases/tag/v5.25.0)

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

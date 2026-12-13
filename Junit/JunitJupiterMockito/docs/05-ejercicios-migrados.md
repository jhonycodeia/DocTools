# Ejercicios migrados de las carpetas originales

[Volver a la guía](../README.md)

| Carpeta | Ejercicios originales | Ejemplos actualizados |
| --- | --- | --- |
| `Junit4` | Fibonacci, aserciones, supuestos, excepciones, orden, categorías, suites, reglas, datos CSV, navegador y contrato SOAP | [Fibonacci](#fibonacci), [JUnit Jupiter](01-junit-jupiter.md), [JUnit Platform](02-junit-platform.md) y [pruebas web de Spring](04-spring.md) |
| `Junit5` | Servicios de artículos y carrito, MVC, HTTP con puerto aleatorio, H2 y aserciones de JSON | [Carrito y ciclo de vida](../src/test/java/dev/junitguia/jupiter/CicloDeVidaTest.java), [cálculos parametrizados](../src/test/java/dev/junitguia/jupiter/ParametrizadasTest.java) y [catálogo de libros y pruebas de Spring](04-spring.md) |
| `Junit5Mockito` | Cuenta y banco, búsqueda de exámenes y preguntas, verificaciones, espías, capturas y respuestas | [Banco](#banco), [exámenes](#exámenes) y [Mockito](03-mockito.md) |

## De JUnit 4 a Jupiter

En Jupiter el mensaje de un `assert` va al final. `assertThrows` y `assertThrowsExactly` reciben una operación acotada y devuelven la excepción para inspeccionar sus datos. `assertAll` evalúa las comprobaciones agrupadas y presenta los fallos juntos. [Guía oficial de migración](https://docs.junit.org/6.1.3/migrating-from-junit4.html)

| JUnit 4 | Jupiter o Platform | Dónde practicar |
| --- | --- | --- |
| `@Before`, `@After`, `@BeforeClass`, `@AfterClass` | `@BeforeEach`, `@AfterEach`, `@BeforeAll`, `@AfterAll` | [CicloDeVidaTest](../src/test/java/dev/junitguia/jupiter/CicloDeVidaTest.java) |
| `@Ignore`, `Assume` | `@Disabled`, condiciones `@Enabled…` y `@Disabled…`, `Assumptions` | [CondicionesTest](../src/test/java/dev/junitguia/jupiter/CondicionesTest.java) |
| `@Test(expected = …)`, regla `ExpectedException` | `assertThrows`, `assertThrowsExactly` | [AsercionesTest](../src/test/java/dev/junitguia/jupiter/AsercionesTest.java) |
| Regla `ErrorCollector` | `assertAll` | [CuentaTest](../src/test/java/dev/junitguia/dominio/banco/CuentaTest.java) |
| Regla `TemporaryFolder` | `@TempDir` | [RecursosTest](../src/test/java/dev/junitguia/jupiter/RecursosTest.java) |
| Regla `TestName` | Parámetro `TestInfo` | [CicloDeVidaTest](../src/test/java/dev/junitguia/jupiter/CicloDeVidaTest.java) |
| Regla `Timeout`, `@Test(timeout = …)` | `@Timeout`, `assertTimeout`, `assertTimeoutPreemptively` | [AsercionesTest](../src/test/java/dev/junitguia/jupiter/AsercionesTest.java) |
| Regla `TestWatcher` y notificaciones de inicio y fin | Extensión `TestWatcher` para resultados y callbacks para el ciclo de vida | [ExtensionesTest](../src/test/java/dev/junitguia/jupiter/ExtensionesTest.java) |
| Reglas `ExternalResource`, `Verifier` y reglas personalizadas | Callbacks `BeforeEachCallback` y `AfterEachCallback`, más extensiones para recursos compartidos | [ExtensionesTest](../src/test/java/dev/junitguia/jupiter/ExtensionesTest.java) |
| `@ClassRule`, `RuleChain` | `BeforeAllCallback`, `AfterAllCallback` y registro ordenado de extensiones con `@Order` | [JUnit Jupiter](01-junit-jupiter.md) |
| `@RunWith(Parameterized.class)`, `@Parameters`, `@Parameter` | `@ParameterizedTest` para un método o `@ParameterizedClass` para un grupo de métodos | [ParametrizadasTest](../src/test/java/dev/junitguia/jupiter/ParametrizadasTest.java), [ClaseParametrizadaTest](../src/test/java/dev/junitguia/jupiter/ClaseParametrizadaTest.java) |
| `@RunWith(Enclosed.class)`, `MockitoJUnitRunner`, `SpringRunner` | `@Nested`, `MockitoExtension`, `SpringExtension` | [JUnit Jupiter](01-junit-jupiter.md), [Mockito](03-mockito.md), [Spring](04-spring.md) |
| `@Category`, `Categories`, `@RunWith(Suite.class)` | `@Tag`, filtros, `@Suite`, selectores | [JUnit Platform](02-junit-platform.md) |
| `@FixMethodOrder` | `@TestMethodOrder` y `MethodOrderer`; `@Order` con `MethodOrderer.OrderAnnotation` | [CicloDeVidaTest](../src/test/java/dev/junitguia/jupiter/CicloDeVidaTest.java) |

## Banco

[`Cuenta`](../src/main/java/dev/junitguia/dominio/banco/Cuenta.java) es un `record` inmutable. `acreditar` y `debitar` devuelven una cuenta con otro saldo. Construye los importes con `new BigDecimal("25.50")` para expresar el valor decimal directamente. `BigDecimal.equals` compara valor y escala, de modo que `25.50` y `25.5` coinciden al usar `compareTo` pero difieren al usar `equals`.

[`Banco`](../src/main/java/dev/junitguia/dominio/banco/Banco.java) calcula los dos saldos antes de publicar el traspaso. Un fallo de validación o de saldo deja intactas las cuentas. `listar()` devuelve una instantánea inmutable. [BancoTest](../src/test/java/dev/junitguia/dominio/banco/BancoTest.java) y [CuentaTest](../src/test/java/dev/junitguia/dominio/banco/CuentaTest.java).

```java
var banco = new Banco();
banco.registrar(new Cuenta("001", "Ana", new BigDecimal("150.00")));
banco.registrar(new Cuenta("002", "Luis", new BigDecimal("150.00")));

banco.transferir("001", "002", new BigDecimal("25.50"));

assertEquals(new BigDecimal("124.50"), banco.consultar("001").saldo());
assertEquals(new BigDecimal("175.50"), banco.consultar("002").saldo());
```

## Exámenes

El servicio busca por fragmento del nombre, sin distinguir mayúsculas. Usa `Optional<Examen>` para expresar una búsqueda sin coincidencia. El ID nulo representa un borrador y se asigna al guardarlo. Las preguntas viven en el agregado y el repositorio de lectura las entrega cuando el servicio pide el examen completo.

| Caso | Qué practica | Ejemplo |
| --- | --- | --- |
| Buscar Matemáticas por nombre y leer sus preguntas | Simular dos dependencias con `given` y comprobar el orden de llamadas con `inOrder` | [ServicioExamenesTest](../src/test/java/dev/junitguia/dominio/examen/ServicioExamenesTest.java) |
| Guardar Física y devolver su ID | Inspeccionar el agregado con `@Captor` y construir el resultado con `willAnswer` | [ServicioExamenesTest](../src/test/java/dev/junitguia/dominio/examen/ServicioExamenesTest.java) |
| Guardar y leer con datos reales de la prueba | Probar el servicio junto con un repositorio en memoria, incluyendo actualización y aislamiento de listas | [RepositorioExamenesEnMemoriaTest](../src/test/java/dev/junitguia/dominio/examen/RepositorioExamenesEnMemoriaTest.java) |

```java
given(examenes.listarResumenes()).willReturn(List.of(matematicas));
given(preguntas.listarPorExamen(5L)).willReturn(List.of("aritmética"));

Examen encontrado = servicio.buscarConPreguntas("matemáticas").orElseThrow();

assertEquals(List.of("aritmética"), encontrado.preguntas());
var orden = inOrder(examenes, preguntas);
orden.verify(examenes).listarResumenes();
orden.verify(preguntas).listarPorExamen(5L);
```

## Ejercicios con dependencias externas

| Ejercicio anterior | Ejercicio local | Alcance |
| --- | --- | --- |
| Selenium con Expedia y la aplicación de pagos | [LibrosControllerTest](../src/test/java/dev/junitguia/spring/LibrosControllerTest.java) y [CatalogoHttpIT](../src/test/java/dev/junitguia/spring/CatalogoHttpIT.java) | Comprueban rutas, estados, JSON y la API con un servidor iniciado en la prueba. La automatización de navegador queda a cargo de Selenium. |
| Escenarios `.feature` de Cucumber con un inicio de sesión externo | [ServicioExamenesTest](../src/test/java/dev/junitguia/dominio/examen/ServicioExamenesTest.java) y [pruebas parametrizadas](../src/test/java/dev/junitguia/jupiter/ParametrizadasTest.java) | Dado/cuando/entonces se expresa con fixtures, `given` y `then`. Las tablas de datos se ejercitan con Jupiter. Los archivos Gherkin requieren el motor de Cucumber. |
| Comparación de WSDL y XSD descargados de servicios SOAP | [DisponibilidadClienteTest](../src/test/java/dev/junitguia/spring/DisponibilidadClienteTest.java) y [LibroJsonTest](../src/test/java/dev/junitguia/spring/LibroJsonTest.java) | La misma idea de fijar un contrato se aplica a una petición HTTP simulada y a un documento JSON local. Una validación SOAP específica requiere su WSDL o XSD. |

## Fibonacci

[`FibonacciTest`](../src/test/java/dev/junitguia/dominio/secuencia/FibonacciTest.java) usa `@CsvSource` para probar la tabla del ejercicio original. El método estático se llama directamente. La implementación iterativa produce un `BigInteger`, así que el término de posición `100` conserva todos sus dígitos.

Desde la carpeta del proyecto puedes correr los ejercicios de banco, exámenes y Fibonacci.

```powershell
.\mvnw.cmd '-Dtest=BancoTest,CuentaTest,ServicioExamenesTest,RepositorioExamenesEnMemoriaTest,FibonacciTest' test
```

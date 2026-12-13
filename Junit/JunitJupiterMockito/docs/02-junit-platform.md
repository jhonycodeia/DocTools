# JUnit Platform

[Volver a la guía](../README.md)

Platform coordina el descubrimiento y la ejecución de motores. Jupiter es el motor de las pruebas Java de esta guía. Surefire, Failsafe y el IDE actúan como clientes de la plataforma.

## Suite, Launcher y Engine Test Kit

| Quiero | Herramienta | Ejemplo |
| --- | --- | --- |
| Lanzar un grupo conocido desde Maven o el IDE | `@Suite`, `@SelectClasses`, `@IncludeTags` | [SuiteDeCatalogoTest.java](../src/test/java/dev/junitguia/jupiter/SuiteDeCatalogoTest.java) |
| Ejecutar pruebas desde otro programa | `LauncherDiscoveryRequestBuilder`, `LauncherFactory.openSession()`, `TestPlan`, `SummaryGeneratingListener` | [PlataformaTest.java](../src/test/java/dev/junitguia/jupiter/PlataformaTest.java) |
| Comprobar qué eventos publicó el motor | `EngineTestKit`, `testEvents()`, `assertStatistics()` | [PlataformaTest.java](../src/test/java/dev/junitguia/jupiter/PlataformaTest.java) |
| Implementar otro marco de pruebas en la JVM | SPI `TestEngine` con un identificador propio, descubrimiento y ejecución | [API de JUnit Platform Engine](https://docs.junit.org/6.1.3/api/org.junit.platform.engine/org/junit/platform/engine/package-summary.html) |

```java
@Suite
@SelectClasses(FixtureDeCatalogo.class)
@IncludeTags("catalogo")
@IncludeEngines("junit-jupiter")
class SuiteDeCatalogoTest {
}
```

| Familia de anotaciones de suite | Casos |
| --- | --- |
| Nombre y ciclo | `@SuiteDisplayName` cambia el identificador visible. `@BeforeSuite` y `@AfterSuite` registran callbacks estáticos |
| Selección | `@SelectClasses`, `@SelectMethod`, `@SelectMethods`, `@SelectPackages`, `@SelectModules`, `@SelectClasspathResource`, `@SelectDirectories`, `@SelectFile`, `@SelectFiles`, `@SelectUris` y `@Select` según el alcance e identificador disponible |
| Filtros | `@IncludeTags`/`@ExcludeTags`, `@IncludeEngines`/`@ExcludeEngines`, `@IncludePackages`/`@ExcludePackages`, `@IncludeClassNamePatterns`/`@ExcludeClassNamePatterns` |
| Configuración | `@ConfigurationParameter` define una clave, `@ConfigurationParametersResource` lee un fichero del classpath y `@DisableParentConfigurationParameters` corta la herencia de configuración del plan exterior |

El test de suite selecciona una clase fixture que Surefire no encuentra por su patrón de nombre habitual. Al seleccionar una clase real que Surefire ya ejecuta, esa clase puede aparecer tanto en la ejecución directa como dentro de la suite. [API de anotaciones de suite](https://docs.junit.org/6.1.3/api/org.junit.platform.suite.api/org/junit/platform/suite/api/package-summary.html).

## Selección y reportes en Maven

```powershell
cd JunitJupiterMockito
.\mvnw.cmd "-Dtest=SuiteDeCatalogoTest" test
.\mvnw.cmd "-Dtest=PlataformaTest" test
.\mvnw.cmd "-Dtest=AsercionesTest#verificaExcepcionesYResultados" test
.\mvnw.cmd "-Dgroups=rapida" test
```

Surefire escribe los resultados unitarios en `target/surefire-reports/`. Failsafe escribe los resultados de integración en `target/failsafe-reports/`. Una condición deshabilitada aparece como omitida. En el modelo de eventos de Platform un supuesto incumplido aparece como aborto. Algunos formatos de reporte agrupan abortos y omisiones en la misma categoría.

El fixture de Engine Test Kit contiene un fallo intencional, una prueba abortada y una omitida. El ejercicio ejecuta esa clase dentro de la API de Platform y verifica los eventos. La prueba que reporta Surefire es el resultado de esas aserciones de eventos. La herramienta `ConsoleLauncher` permite el mismo tipo de descubrimiento desde una consola. [Guía de herramientas de ejecución](https://docs.junit.org/6.1.3/running-tests/index.html).

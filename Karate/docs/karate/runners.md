# Runners, configuración y reportes

## Elegir un runner

| Clase | API | Cuándo copiarlo |
| --- | --- | --- |
| [KarateParaleloTest](../../src/test/java/dev/mascotas/karate/runners/KarateParaleloTest.java) | `Runner.path(...).parallel(4)` → `SuiteResult` | Suite de CI, múltiples features, propiedades por ejecución, listener y reportes HTML, JUnit XML, Cucumber JSON y JSONL. |
| [KarateJUnitTest](../../src/test/java/dev/mascotas/karate/runners/KarateJUnitTest.java) | `@Karate.Test` y `Karate.run(...)` | Ver escenarios como pruebas dinámicas dentro de JUnit en el IDE. |
| [KarateSecuencialTest](../../src/test/java/dev/mascotas/karate/runners/KarateSecuencialTest.java) | `Runner.path(...).tags("@interop").parallel(1)` | Ejecutar un subconjunto en orden de ejecución secuencial, con informe propio. |
| [KarateJavaTest](../../src/test/java/dev/mascotas/karate/runners/KarateJavaTest.java) | `Runner.runFeature(ruta, mapa)` → `FeatureResult` | Pasar argumentos a un feature desde Java y leer lo que devuelve. El feature de delegación llama al escenario real usando `@name`. |
| [KarateNavegadorEjercicio](../../src/test/java/dev/mascotas/karate/runners/KarateNavegadorEjercicio.java) | `Runner.path(...).tags("@ui").parallel(1)` | Ejercicio optativo de navegador headless. Usa un documento HTML local y un navegador Chromium instalado. |

### Comandos desde PowerShell

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd test '-Dtest=KarateParaleloTest'
.\mvnw.cmd test '-Dtest=KarateJUnitTest'
.\mvnw.cmd test '-Dtest=KarateSecuencialTest'
.\mvnw.cmd test '-Dtest=KarateJavaTest'
.\mvnw.cmd test '-Dtest=KarateNavegadorEjercicio' '-Dlab.chrome=C:/Program Files/Google/Chrome/Application/chrome.exe'
.\mvnw.cmd test '-Dtest=KarateNavegadorEjercicio' '-Dlab.chrome=C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
```

En Linux o macOS sustituye `.\mvnw.cmd` por `sh ./mvnw` y adapta la ruta al binario del navegador. Puedes omitir `lab.chrome` para dejar que el driver lo busque. El ejercicio se verificó en Windows con Edge en modo headless mediante CDP. Su etiqueta `@manual` lo excluye de la suite paralela y Surefire abre su clase solo al seleccionarla.

## Inyectar propiedades del runner

```java
SuiteResult resultado = Runner.path("classpath:ejercicios/crud")
        .tags("@smoke")
        .karateEnv("local")
        .systemProperty("lab.baseUrl", baseUrl())
        .systemProperty("lab.cliente", "demo")
        .outputDir("target/karate-reports/smoke")
        .parallel(2);
```

`systemProperty()` alimenta `karate.properties` en el ámbito de la ejecución. Mantiene el puerto aleatorio sin escribir propiedades globales de la JVM. `karateEnv()` selecciona el archivo complementario de ambiente. La lectura queda en [karate-config.js](../../src/test/resources/karate-config.js) y [karate-config-local.js](../../src/test/resources/karate-config-local.js).

| Método | Resultado |
| --- | --- |
| `path(String...)` y `path(List<String>)` | Ejecuta archivos o carpetas. `classpath:` resuelve los recursos copiados por Maven. |
| `features(Feature...)` | Recibe objetos Gherkin ya parseados, útiles cuando Java construye o selecciona los features. |
| `tags(String...)` | Filtra por etiquetas y permite selección AND, OR y negación. |
| `configDir(String)` | Cambia la carpeta de búsqueda del archivo de configuración. |
| `systemProperty(String, String)` y `karateEnv(String)` | Proveen valores para el runtime de Karate y sus ambientes. |
| `parallel(int)` | Ejecuta la selección y devuelve el resultado. Debe ser el último método del builder. |
| `threads(int)` y `hierarchical(boolean)` | Ajustan el runner de JUnit y los nodos de su árbol. |
| `relativeTo(Class<?>)` | Permite búsquedas relativas al paquete cuando se prefiere esa estructura. |
| `outputDir(...)`, `outputHtmlReport(...)`, `outputJunitXml(...)`, `outputCucumberJson(...)`, `outputJsonLines(...)` | Controlan la carpeta y los formatos. Algunos flags se exponen en `Runner.Builder` aunque el wrapper de JUnit de la versión fijada tenga menos métodos. |
| `listener(...)` | Observa eventos de suite, feature, escenario, paso o HTTP. El ejemplo comprueba `SUITE_EXIT`. |
| `workingDir(...)` y `backupOutputDir(boolean)` | Ajustan la resolución de recursos relativos y la copia de un reporte anterior. |
| `httpClientFactory(...)` y `driverProvider(...)` | Permiten inyectar un transporte HTTP o proveer las sesiones del navegador. |
| `isFailed()`, `getErrors()`, `getScenarioCount()` | Consultan el resultado y hacen fallar JUnit si no se ejecutan pruebas seleccionadas o falla alguna. |

La referencia reciente incluye `scenarioName()` y `dryRun()`. Para el runner programático de este repositorio se verificó el filtro por etiquetas. El API de 2.0.0 expone `dryRun(true)`, pero en la prueba local el runner ejecutó una petición real con esa opción. Usa una versión donde hayas verificado el comportamiento antes de aplicar esa opción a un entorno con efectos secundarios. [Java API](https://docs.karatelabs.io/advanced/java-api/) · [JUnit](https://docs.karatelabs.io/running-tests/junit/) · [Ejecución paralela](https://docs.karatelabs.io/running-tests/parallel-execution/)

## CLI, IDE y CI

- En el IDE abre `KarateJUnitTest` para descubrir pruebas JUnit. Para probar un `.feature` desde el CLI, inicia la app con `spring-boot:run` y prepara el classpath del proyecto. El puerto predeterminado que usa la configuración con un servidor externo es 8080.
- El CLI de Karate y los runners Java son entradas diferentes al mismo DSL. En releases recientes se puede ejecutar `karate run -t @smoke …` y usar `-e` para ambiente o `-T` para threads. Los ejemplos que usan `Java.type` con una clase de este proyecto necesitan `target/test-classes` en el classpath. Para este proyecto la vía verificada es Maven.
- `karate.options` y `karate.env` son opciones de ejecución descritas en la documentación actual. Usa `-Dtest=KarateParaleloTest` o un filtro del builder para hacer la selección de esta versión reproducible.
- En CI ejecuta `clean verify` y archiva `target/karate-reports/paralelo` junto con `target/surefire-reports`.

[CLI y filtros](https://docs.karatelabs.io/running-tests/command-line/) · [Reportes](https://docs.karatelabs.io/running-tests/test-reports/)

## Leer los reportes

| Archivo o carpeta | Uso |
| --- | --- |
| `target/karate-reports/paralelo/karate-summary.html` | Abre los features y examina paso, petición, respuesta y aserción. |
| `target/karate-reports/paralelo/karate-timeline.html` | Observa superposición y duración de escenarios. |
| `target/karate-reports/paralelo/junit-xml` | XML generado por Karate. |
| `target/karate-reports/paralelo/cucumber-json` | Datos para consumidores del formato Cucumber. |
| `target/karate-reports/paralelo/karate-json/karate-events.jsonl` | Eventos de la suite en JSON Lines. |
| `target/surefire-reports` | Resultado de las clases JUnit que ejecutó Maven. |

En un entorno restrictivo que permite leer el caché local ya poblado, esta fue la variante offline de Maven usada para verificar el laboratorio:

```powershell
.\mvnw.cmd -o -B '-Daether.syncContext.named.factory=rwlock-local' '-Daether.syncContext.named.nameMapper=gav' clean verify
```

Los flags de bloqueo se usaron porque el caché de Maven de esa sesión era de solo lectura.

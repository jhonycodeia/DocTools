# Referencia de Karate para el laboratorio

Esta guía usa Karate 2.0.0 para los ejemplos del repositorio. La documentación oficial del sitio también describe versiones posteriores. Usa las notas de versión antes de copiar una opción nueva. [Referencia de sintaxis](https://docs.karatelabs.io/api-reference/syntax-reference/) · [Palabras clave](https://docs.karatelabs.io/api-reference/keywords/) · [Release 2.0.0](https://github.com/karatelabs/karate/releases/tag/v2.0.0)

## Dónde usar cada palabra clave

| Grupo | Sintaxis | Uso |
| --- | --- | --- |
| Estructura | `Feature:`, `Background:`, `Scenario:` | Archivo, pasos comunes y caso independiente. |
| Datos por fila | `Scenario Outline:`, `Examples:`, `<nombre>` | Tabla estática, columna `!` para expresión JS y sustitución textual. |
| Prefijos | `Given`, `When`, `Then`, `And`, `But`, `*` | Leen como precondición, acción, resultado o continuación. |
| Variables | `def`, `text`, `table`, `copy` | Declarar, conservar texto multilínea, construir una lista o copiar valor. |
| Cambios | `set`, `remove`, `replace` | Editar propiedad o nodo, borrar una propiedad y rellenar un texto por tokens. |
| Selección | `get`, `$.campo`, `$[*].id`, `/ficha/nombre` | Extraer mediante JsonPath o XPath y guardar el resultado en una variable. |
| Conversión | `json`, `xml`, `string`, `xmlstring`, `csv`, `yaml` | Interpretar formatos y serializar a texto. Para bytes, el ejercicio usa `karate.toBytes([…])`. |
| Flujo | `assert`, `match`, `eval`, `if (…)` | Comparar, evaluar una condición o ejecutar JavaScript. |
| Diagnóstico | `print`, `doc`, `karate.embed()` | Mostrar valores y añadir contenido al reporte. En 2.0.0, `doc` usa la ruta a un recurso HTML o su configuración. |
| Composición | `call`, `callonce`, `read()` | Ejecutar features, reutilizar su resultado y leer archivos o funciones. |
| HTTP | `url`, `path`, `method`, `request`, `status` | URL base, segmentos, envío, cuerpo y estado esperado. |
| Metadatos | `param`, `params`, `header`, `headers`, `cookie`, `cookies` | Añadir valores individuales o mapas para la siguiente petición. |
| Formularios | `form field`, `form fields` | Cuerpo URL-encoded. Los valores forman parte del cuerpo. |
| Multipart | `multipart field(s)`, `multipart file(s)`, `multipart entity` | Partes de texto, archivos y parte descrita mediante un objeto. |
| SOAP | `soap action` | Envía el XML usando POST y su acción SOAP. |
| Esperas HTTP | `retry until`, `configure retry` | Repetir una petición hasta que se cumpla una expresión JS. Coloca el paso antes de `method`. |
| UI | `configure driver`, `driver`, `input()`, `click()`, `waitFor()`, `waitForText()` | Configurar CDP/WebDriver, navegar e interactuar con el DOM. |

Después de `method`, Karate publica `response`, `responseStatus`, `responseHeaders`, `responseCookies`, `responseTime` y `responseBytes`. La siguiente petición sustituye esos valores. Guarda los que debas conservar. El ejercicio HEAD admite `null` o una secuencia de bytes vacía. Para las cabeceras, `match header` evita depender de mayúsculas y minúsculas.

```gherkin
* def respuestaAnterior = response
* def encabezados = responseHeaders
* assert responseTime >= 0
```

El acceso a `prevRequest` y el objeto `karate.response` aparece en guías más recientes. Aquí se verifica lo enviado mediante endpoints de eco y el evento HTTP del Runner está disponible para observación desde Java. [Solicitudes](https://docs.karatelabs.io/http-requests/making-requests/) · [Multipart](https://docs.karatelabs.io/http-requests/multipart-requests/) · [Java API](https://docs.karatelabs.io/advanced/java-api/)

## Match

| Expresión | Semántica |
| --- | --- |
| `==` y `!=` | Igualdad estructural y desigualdad. En arreglos la igualdad conserva el orden. |
| `contains` y `!contains` | Comprueba presencia parcial o ausencia. Puede usarse en cadenas, objetos y listas. |
| `contains only` | Coincidencia de los miembros, independiente del orden en arreglos. |
| `contains any` | Basta con alguna coincidencia. |
| `contains deep` | Compara de forma parcial también dentro de objetos anidados. |
| `contains only deep` | Comparación recursiva de contenidos con arreglos en cualquier orden. |
| `match each` | Aplica un operador y un patrón por elemento. |
| `match header` | Aplica la comparación al valor de una cabecera. |
| `assert` | Evalúa JavaScript booleano. Para objetos complejos, `match` genera un diagnóstico por ruta. |

| Marcador | Ejemplo |
| --- | --- |
| Tipos | `#string`, `#number`, `#boolean`, `#array`, `#object` |
| Presencia | `#present`, `#notpresent`, `#null`, `#notnull`, `#ignore` |
| Formato y condición | `#uuid`, `#regex [A-Z]+`, `#? _ > 0`, `#number? _ <= 100` |
| Opcionalidad | `##string` admite una propiedad ausente o nula, o una cadena cuando está presente. |
| Arreglos | `#[2]` exige dos elementos. `#[2] #string` además comprueba sus tipos. `#[] item` aplica el esquema nombrado. |
| Contexto | `_` es el valor actual, `$` la raíz del valor comprobado y `_$` la fila del `match each`. |
| Esquemas | `#(variable)` inserta un valor en una expresión embebida. `##(variable)` omite el campo cuando su valor es nulo. |

Usa `def documento = { clave: '#(valor)' }` para una plantilla del DSL. Si una llamada requiere un objeto construido con referencias de JavaScript puro, constrúyelo antes y pásalo como variable. Por ejemplo, `* def entrada = ({ mascotaId: alta.mascotaId })`. Las expresiones `#(...)` se evalúan de forma diferente según el contexto, por lo que la suite usa `set` para parametrizar plantillas HTTP externas y argumentos explícitos para compartir datos. [Comparaciones](https://docs.karatelabs.io/assertions/match-keyword/) · [Marcadores](https://docs.karatelabs.io/assertions/fuzzy-matching/)

## Variables implícitas y etiquetas

- `__arg` contiene el argumento en un feature llamado y `__loop` su índice en una llamada con arreglo.
- `__row` y `__num` exponen la fila y su índice en un outline. `<columna>` se sustituye en texto. Las columnas con `!` se evalúan como JavaScript.
- `@name=valor` permite dirigir una llamada al escenario deseado. `@setup[=nombre]` marca un preparador ejecutado al resolver casos dinámicos.
- `@smoke`, `@crud` y `@manual` son etiquetas del proyecto. `@ignore` es una etiqueta reservada para excluir ejecuciones normales.
- `tags("@crud", "~@manual")` combina condiciones con AND. `tags("@http,@crud")` selecciona con OR. En la suite se usan rutas y etiquetas para limitar el alcance de cada runner.
- Versiones recientes incluyen etiquetas especiales de entorno, exclusión mutua `@lock` y control de reportes `@report=false`. Consulta las notas de versión antes de usarlas en un proyecto fijado a 2.0.0. [Etiquetas](https://docs.karatelabs.io/running-tests/tags/)

## Configuración

| Opción o archivo | Propósito |
| --- | --- |
| `karate-config.js` | Devuelve variables para los escenarios. Lee URL y nombre de cliente desde `karate.properties`. |
| `karate-config-local.js` | Complementa la configuración cuando el runner indica `local` mediante `karateEnv`. |
| `connectTimeout` y `readTimeout` | Límites de conexión y lectura en milisegundos. |
| `headers` y `cookies` | Valores reutilizables. `configure headers` acepta un mapa o una función según el caso. |
| `retry` | `count` e `interval` para polling. La condición de `retry until` se escribe en JavaScript. |
| `followRedirects`, `proxy`, `ssl` | Redirecciones, proxy explícito y opciones TLS del cliente. |
| `xmlNamespaceAware` | Interpretación de namespaces XML. Para XML con prefijos explícitos, revisa también `xmlNamespaces` en la versión instalada. |
| `driver` | Tipo de navegador, ejecutable, URL del driver remoto, modo headless y límites de espera. |
| `afterScenario` y `afterFeature` | Ganchos para evidencia y limpieza. Ejecuta limpieza de recursos al final del caso o desde un gancho adecuado. |
| `logging` y `auth` | Configuración de registros y autenticación según versión. Para ejemplos de credenciales consulta las referencias oficiales con los datos de tu entorno de prueba. |

El proyecto usa un servidor HTTP local y una credencial inventada en el mock. Los reportes pueden conservar cabeceras, cuerpos y variables, por lo que usa datos de prueba. [Configuración](https://docs.karatelabs.io/core-syntax/configuration/) · [Logging](https://docs.karatelabs.io/running-tests/logging/)

## API de JavaScript y Java

| Familia | Utilidades para consultar |
| --- | --- |
| Entorno y contexto | `karate.env`, `karate.properties`, `karate.get()`, `karate.set()`, `karate.configure()`, `karate.tags`, `karate.tagValues` |
| Composición | `karate.call()`, `karate.callSingle()`, `karate.setup()` y `karate.setupOnce()` |
| Datos | `karate.readAsString()`, `karate.readAsBytes()`, `karate.jsonPath()`, `karate.xmlPath()`, `karate.typeOf()` y `karate.toBytes()` |
| Colecciones | `karate.map()`, `filter()`, `merge()`, `append()`, `distinct()`, `sort()`, `range()`, `repeat()`, `keysOf()`, `valuesOf()` y `sizeOf()` |
| Utilidades | `karate.uuid()`, `urlEncode()`, `urlDecode()`, `pretty()`, `prettyXml()` y `match()` |
| Resultados y recursos | `karate.log()`, `embed()`, `start()`, `abort()` y `fail()` |
| Java | `Java.type(...)` carga una clase. La suite utiliza UUID, Base64 y una clase Java de test para CONNECT. En Java, `Runner.runFeature()` recibe un mapa y entrega un `FeatureResult`. |

`karate.start()` arranca el mock del laboratorio. Dentro de su feature, `pathMatches()` y `methodIs()` seleccionan rutas. Las variables `request`, `pathParams` y `responseHeaders` permiten modelar el contrato. Coloca la ruta por defecto como último escenario. [Karate Object API completa](https://docs.karatelabs.io/advanced/karate-object/) · [Mock server](https://docs.karatelabs.io/extensions/test-doubles/) · [Hooks Java](https://docs.karatelabs.io/advanced/java-api/)

## Otras capacidades y requisitos

Esta sección sirve de índice para copiar ejemplos oficiales según la versión, el entorno y el módulo. La suite Maven principal usa API, DSL y dobles locales. El ejercicio CDP tiene su propio runner.

| Capacidad | Cómo se usa | Referencia |
| --- | --- | --- |
| Navegador | CDP con Chromium, WebDriver W3C para otros navegadores, locators CSS/XPath, `locate`, `exists`, `waitUntil`, `script`, iframes, ventanas, teclado, ratón, screenshots y driver pooling. | [UI Testing](https://docs.karatelabs.io/extensions/ui-testing/) |
| Rendimiento | Integración con Gatling, simulaciones Java y reutilización de features con modelos de carga. Requiere artefacto y plugin de Gatling. | [Performance Testing](https://docs.karatelabs.io/extensions/performance-testing/) |
| Polling y asincronía | Reintentos acotados para consistencia eventual. Consulta la versión para `listen`, `karate.signal()`, WebSocket y esperas sobre mensajes. | [Polling y async](https://docs.karatelabs.io/advanced/polling-and-async/) |
| Protocolos y extensiones comerciales | gRPC, Kafka, WebSocket por sesiones y webhooks pueden requerir motor, licencia o infraestructura adicional. | [Enterprise](https://docs.karatelabs.io/extensions/enterprise/) · [gRPC](https://docs.karatelabs.io/extensions/grpc/) · [WebSocket](https://docs.karatelabs.io/extensions/websocket/) |
| Visual | Comparación de imágenes con el módulo visual de v2 y baselines. Las capturas del driver también pueden incorporarse al reporte. | [Migración a v2](https://docs.karatelabs.io/getting-started/migration-from-v1/) |
| OpenAPI, Excel, Xplorer y Agent | Contratos OpenAPI, recursos de hojas de cálculo, herramientas de autoría e integraciones de extensiones. | [Módulos de extensión](https://github.com/karatelabs/karate/blob/main/docs/EXT.md) · [Ejemplos oficiales](https://docs.karatelabs.io/extensions/examples-and-demos/) |

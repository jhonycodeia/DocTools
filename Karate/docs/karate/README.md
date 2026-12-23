# Ejercicios de Karate

Cada feature contiene una práctica que puedes ejecutar desde Maven o abrir individualmente en el editor. Para los ejemplos HTTP de la suite, el runner inicia Spring Boot en un puerto libre. Los ejercicios del DSL y el mock pueden ejecutarse por sí mismos.

## Recorrido

| Tema | Feature | Práctica |
| --- | --- | --- |
| CRUD | [consultar](../../src/test/resources/ejercicios/crud/consultar.feature) | GET de colección, combinar filtros, seleccionar un arreglo y comprobar un 404. |
| CRUD | [ciclo](../../src/test/resources/ejercicios/crud/ciclo.feature) | POST delegado, PUT repetido, PATCH parcial, DELETE y seguimiento del recurso. |
| Validación | [validacion](../../src/test/resources/ejercicios/crud/validacion.feature) | Cambiar una entrada por fila, comprobar 400 y 404, enviar JSON inválido. |
| Métodos | [metodos](../../src/test/resources/ejercicios/http/metodos.feature) | HEAD, OPTIONS, TRACE, CONNECT y 405 para una ruta sin POST. |
| Formatos | [formatos](../../src/test/resources/ejercicios/http/formatos.feature) | Query, cookies, cabeceras, formularios, multipart y SOAP/XPath. |
| Composición | [dinamicos](../../src/test/resources/ejercicios/composicion/dinamicos.feature) | Outline con CSV, llamada por fila, llamada por arreglo, alcance y cachés. |
| Aserciones | [aserciones](../../src/test/resources/ejercicios/dsl/aserciones.feature) | Comparación profunda, operadores de inclusión, esquemas y predicados. |
| Datos e interoperabilidad | [modelado](../../src/test/resources/ejercicios/dsl/modelado.feature) | JSON/XML, CSV/YAML, expresiones, utilidades y acceso a Java. |
| Mock | [clinica](../../src/test/resources/ejercicios/mocks/clinica.feature) | Servidor doble con estado, polling y cabecera Basic de muestra. |
| Navegador | [ficha](../../src/test/resources/ejercicios/navegador/ficha.feature) | Ejercicio optativo de selectores, formulario, espera y captura. |

## Copiar un POST con expectativas externas

```gherkin
Given url baseUrl
And path 'api', 'mascotas'
And request read('classpath:datos/request/mascotaRequest.json')
When method post
Then status 201
And match response == read('classpath:datos/response/mascotaResponse.json')
```

Guarda JSON, XML y texto de entrada bajo [datos/request](../../src/test/resources/datos/request). Guarda valores esperados y esquemas bajo [datos/response](../../src/test/resources/datos/response). `read()` usa la extensión para convertir el archivo. Para enviar deliberadamente JSON inválido se usa `karate.readAsString()` y una cabecera explícita. `classpath:` comienza en la raíz de los recursos de prueba. La carpeta `target/test-classes` contiene la copia procesada por Maven.

Para un dato variable, lee primero el cuerpo en `def` y cambia las propiedades necesarias con `set`. Para un contrato estable compara con un esquema externo usando marcadores como `#number` y `#string`. Para comprobar solo algunas propiedades, usa `match response contains read(...)`.

## Llamar otros escenarios por nombre

El [feature de soporte](../../src/test/resources/soporte/mascotas.feature) declara `@name=crear`, `@name=consultar` y `@name=borrar`. Este patrón crea una mascota nueva, comprueba un campo y borra ese mismo registro.

```gherkin
* def alta = call read('classpath:soporte/mascotas.feature@name=crear')
* match alta.mascotaId == '#number'
* def consulta = call read('classpath:soporte/mascotas.feature@name=consultar') alta
* match consulta.mascotaConsultada == alta.mascota
* def baja = call read('classpath:soporte/mascotas.feature@name=borrar') alta
```

- `def salida = call read(...) args` obtiene las variables devueltas en un objeto. Pasa un mapa de argumentos, por ejemplo `alta` o `__row`.
- `call read(...)` sin asignación comparte las variables. El ejemplo de etiqueta usa `nombre` del escenario que llama.
- Si pasas una lista, Karate llama una vez por elemento y devuelve una lista de resultados. Cada objeto expone las variables del escenario invocado.
- `callonce` reutiliza el resultado dentro del feature. `karate.callSingle()` comparte el resultado en la ejecución, incluso al correr en paralelo. Usa ambos con datos estables de solo lectura.
- `@setup=lotes` prepara los datos. La tabla `Examples` de una sola celda evalúa `karate.setup('lotes').filas` y ejecuta un escenario por registro.

## Equivalencias con info.md

| Apunte | Implementación en el laboratorio |
| --- | --- |
| `Give Then And When` | `Given` declara precondiciones, `When` ejecuta y `Then` comprueba. `And` y `But` encadenan pasos. `*` es un prefijo genérico. |
| `@create_sucessfull` | Conservado como etiqueta del ejemplo original. Las llamadas del laboratorio usan `@name=crear`. |
| `$.message` y `$.data` | Se usa `$.detail` para el error de Spring y `response[0]` para la primera coincidencia. |
| `Authorization` y `Base64` | El mock verifica el esquema Basic con datos de demostración; `Java.type(...)` codifica la muestra. |
| `merge`, `concat` y `race` | Se usan como nombres de filas de una tabla de datos, como en el apunte. `karate.merge()` sí aparece como utilidad de objetos en el ciclo CRUD. |
| `karate.properties['lab.baseUrl']` | `karate-config.js` lee la propiedad. El runner la inyecta con `systemProperty()`. |
| `<valor>` y `Examples` | El caso de validación usa `<campo>` y `<verbo>`. El outline dinámico además recibe un `__row` por fila. |

[Reutilización de features](https://docs.karatelabs.io/reusability/calling-features/) · [Escenarios dinámicos](https://docs.karatelabs.io/reusability/dynamic-scenarios/) · [Etiquetas](https://docs.karatelabs.io/running-tests/tags/)

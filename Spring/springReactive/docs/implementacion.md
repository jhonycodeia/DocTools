# Implementación de WebFlux y Reactor

[Volver al README](../README.md) · [Peticiones REST](api.md) · [Pruebas](pruebas.md)

## De la petición a la suscripción

```mermaid
flowchart LR
    Cliente["Cliente HTTP"] --> WebFlux["Reactor Netty y WebFlux"]
    WebFlux --> Controlador["Controlador anotado o RouterFunction"]
    Controlador --> Pipeline["Mono o Flux"]
    Pipeline --> HTTP["WebClient: dependencias HTTP"]
    Pipeline --> Datos["Repositorio R2DBC: PostgreSQL"]
    Pipeline --> Respuesta["JSON, texto o SSE"]
```

El controlador construye un `Publisher` y WebFlux lo suscribe al procesar la respuesta. El suscriptor solicita elementos y puede cancelar. La aplicación mantiene la composición reactiva hasta el cliente HTTP y el repositorio. En el laboratorio, la única operación bloqueante simulada está encapsulada en el [ejercicio funcional](#flujo-contexto-y-adaptación-de-código-síncrono).

| Elemento | Qué representa | Ejercicio |
| --- | --- | --- |
| `Mono<T>` | De cero a un elemento, más finalización o error | `GET /api/fuentes/mono/just` |
| `Flux<T>` | De cero a muchos elementos, más finalización o error | `GET /api/fuentes/flux/range` |
| `onNext` | Entrega un dato a quien se suscribió | `just`, `range`, `generate` |
| `onComplete` | Termina correctamente, incluso con cero elementos | `Mono.empty()` |
| `onError` | Termina la secuencia con un fallo | `Mono.error(...)` |
| `request(n)` | Demanda de hasta `n` elementos hacia el productor | [StepVerifier con demanda inicial cero](../src/test/java/com/doctools/springreactive/reactor/OperadoresTest.java) |
| `cancel()` | Señal hacia el productor para abandonar la suscripción | SSE o la dependencia pendiente en el modo estricto |

`Mono.never()` permanece sin señales durante la suscripción. El endpoint le pone un `timeout` para que la petición termine con un valor alternativo. Un flujo vacío completa de inmediato y por eso se puede manejar con `switchIfEmpty`.

## Creación y transformación

| Operador | Uso en el código | Experimento |
| --- | --- | --- |
| `Mono.just`, `Flux.just` | Capturan valores ya disponibles al construir el publicador | Las dos suscripciones a `just` reciben `[1,1]` |
| `justOrEmpty` | Convierte un `Optional` en valor o finalización vacía | Prueba `/api/fuentes/mono/just-or-empty` |
| `defer` | Crea un publicador por suscripción | En retry cada petición recibe su propio contador |
| `fromSupplier` | Calcula un valor al suscribirse | Dos suscripciones reciben `[2,3]` |
| `cache` | Reproduce la señal del primer acceso al mismo Mono | Dos suscripciones reciben `[4,4]`, dentro de una sola petición |
| `fromIterable`, `range` | Producen datos a partir de una colección o un intervalo de enteros | Compara sus arreglos en `/api/fuentes/flux/{fuente}` |
| `generate` | Emite uno por invocación del generador, con estado local | El generador se detiene después del 3 |
| `map`, `filter` | Transforma un valor o lo descarta de forma síncrona | Selecciona pares y multiplica por diez en `lotes` |
| `then`, `thenReturn` | Continúa después de que finaliza la operación previa | Devuelve el ID después del temporizador |
| `collectList` | Espera que termine un flujo finito y lo reúne en un Mono | El lote responde con todos los productos guardados |

### Orden y concurrencia

Los IDs 1, 2 y 3 simulan tareas de 300, 200 y 100 ms mediante `Mono.delay`. La concurrencia es una forma de solapar suscripciones. Reactor decide dónde ejecutar cada tramo según los productores y los operadores de planificación.

| Operador | Suscripciones | Orden de emisión | Duración nominal |
| --- | --- | --- | --- |
| `flatMap(tarea, 3)` | Hasta tres en curso | `[3,2,1]` con las demoras del ejercicio | ~300 ms |
| `flatMapSequential(tarea, 3)` | Hasta tres en curso | `[1,2,3]` al retener resultados adelantados | ~300 ms |
| `concatMap(tarea)` | Una por vez | `[1,2,3]` en orden natural | ~600 ms |

Usa las duraciones como modelo para leer las pruebas con tiempo virtual. El tiempo HTTP incluye planificación, red y serialización. Una tarea temprana lenta puede acumular resultados en `flatMapSequential`. La concurrencia explícita también limita llamadas simultáneas a una dependencia.

### Combinar publicadores

| Operador | Semántica | Ejemplo |
| --- | --- | --- |
| `Mono.zip` | Reúne un valor de cada fuente. Si una termina vacía, el resultado también queda vacío | `zip?vacio=true` |
| `Flux.zip` | Empareja por posición hasta agotar una fuente | Tres textos y dos números producen dos pares |
| `Flux.merge` | Se suscribe a las dos fuentes y emite según disponibilidad | `["rápida","lenta"]` |
| `Flux.concat` | Espera la finalización de una fuente antes de suscribirse a la siguiente | `["lenta","rápida"]` |
| `firstWithSignal` | Reenvía la primera fuente con una señal y cancela las demás. Una señal ganadora puede ser un valor, error o fin vacío | `["rápida"]` |
| `zipDelayError` | Espera la finalización de las otras fuentes antes de propagar el error y puede agrupar errores simultáneos | Modo `esperar` |

### Resiliencia y efectos condicionales

El [cliente WebClient](../src/main/java/com/doctools/springreactive/orquestacion/ClienteDependencias.java) usa `retrieve().bodyToMono(...)`. Convierte errores de la comunicación y el plazo de tres segundos en una excepción de dominio. Los endpoints de inventario y precio permiten inducir un 503 con `falla=true`.

| Política | Operador | Cuándo se recupera | Qué entrega |
| --- | --- | --- | --- |
| Estricta | `zip` + `onErrorResume` | En el primer error, por el que se cancela la suscripción pendiente | 503 con la dependencia que falló, o 200 con ambos valores sanos |
| Parcial | Cada rama aplica `onErrorResume` antes de `zip` | Por cada dependencia fallida | 200 con valores sanos y el estado de cada rama |
| Esperar | `zipDelayError` + `onErrorResume` | Al terminar ambas operaciones | 503 con el fallo observado, o 200 con los dos valores |

La recuperación incrementa `lab.orquestacion.recuperaciones` y escribe un aviso. El camino completo de éxito devuelve los valores sin ejecutar esa acción. La cancelación de una suscripción HTTP libera el interés del cliente en la respuesta. Una operación que ya empezó en un servidor remoto puede finalizar igualmente.

En el [ejercicio de resiliencia](../src/main/java/com/doctools/springreactive/reactor/resiliencia/ResilienciaController.java), `switchIfEmpty` atiende un resultado ausente, `onErrorReturn` reemplaza un error conocido y `timeout` pone un límite. `retryWhen` vuelve a suscribirse hasta dos veces después del primer intento y filtra una clase de fallo específica. Reintentar una escritura puede duplicar efectos si el primer intento llegó al servidor. El ejercicio reintenta una lectura simulada.

### Flujo, contexto y adaptación de código síncrono

| Mecanismo | Comportamiento |
| --- | --- |
| `Flux.interval().take(5).onBackpressureBuffer(5)` | Produce cinco pulsos, conserva los pendientes si el cliente demora su demanda y codifica cada valor como `ServerSentEvent` |
| `limitRate(4)` y `buffer(2)` | Limita los lotes de demanda hacia arriba y agrupa dos valores de salida por lote. El último puede venir incompleto |
| `contextWrite` y `deferContextual` | Propagan y leen datos asociados a una suscripción, como el ID de petición |
| `Mono.fromCallable(...).subscribeOn(Schedulers.boundedElastic())` | Aísla una simulación de código legado bloqueante del bucle de Netty |
| `RouterFunction` | Registra una ruta con un predicado HTTP y un manejador que devuelve `Mono<ServerResponse>` |

## Persistencia y transacciones

La entidad mapea la tabla `lab_producto`. El [repositorio](../src/main/java/com/doctools/springreactive/persistencia/ProductoRepository.java) genera consultas derivadas y usa SQL parametrizado para modificar y borrar. El número de filas afectadas permite traducir IDs inexistentes a 404. `schema.sql` define la clave primaria generada, el nombre único y el precio positivo.

El lote transaccional devuelve un `Mono<List<Producto>>`. `concatMap` encadena escrituras sobre la conexión asociada a la transacción reactiva. Al fallar una inserción por duplicado, el error atraviesa el límite transaccional, Spring revierte el lote y el controlador convierte el error en un 409. Las pruebas HTTP comprueban que los nombres previos desaparecen de la consulta al terminar la transacción.

## Anotaciones del proyecto

| Anotación o contrato | Función |
| --- | --- |
| `@SpringBootApplication` | Inicia Boot, la configuración automática y el escaneo de componentes |
| `@RestController` | Registra un controlador que serializa el resultado en el cuerpo HTTP |
| `@RequestMapping` | Define el prefijo del controlador |
| `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping` | Asocian cada método a una operación HTTP |
| `@PathVariable`, `@RequestParam`, `@RequestHeader`, `@RequestBody` | Enlazan ruta, parámetros, cabeceras y cuerpo respectivamente |
| `@Valid`, `@NotBlank`, `@Size`, `@DecimalMin` y compañía | Validan los DTO y sus elementos anidados mediante Jakarta Validation |
| `@ResponseStatus` y `ResponseEntity` | Declaran el código fijo o construyen un código y cabeceras según el resultado |
| `@ExceptionHandler` y `ProblemDetail` | Transforman un error de persistencia en una respuesta HTTP estructurada |
| `@Service`, `@Component` | Permiten inyectar un servicio de dominio o un adaptador por constructor |
| `@Table`, `@Id`, `@Column`, `ReactiveCrudRepository` | Mapean la entidad y sus columnas, y generan un repositorio reactivo |
| `@Query`, `@Modifying` | Ejecutan SQL explícito y reciben el número de filas modificadas |
| `@Transactional` | Delimita una transacción asociada al contexto reactivo de la suscripción |
| `@Configuration`, `@Bean`, `@Profile` | Registran la ruta funcional y habilitan la configuración AWS mediante perfil |
| `@Value` | Inyecta región, espacio de nombres o URL desde la configuración |

El [ejercicio de mensajería](mensajeria.md) muestra otro origen de un `Mono`. `fromFuture` adapta la confirmación de `SqsAsyncClient` y el manejador devuelve 202 al recibir el identificador de SQS. Lambda procesa el mensaje de forma independiente.

Referencias de [controladores anotados](https://docs.spring.io/spring-framework/reference/web/webflux/controller.html), [rutas funcionales](https://docs.spring.io/spring-framework/reference/web/webflux-functional.html), [Project Reactor](https://projectreactor.io/docs/core/release/reference/) y [Spring Data R2DBC](https://docs.spring.io/spring-data/relational/reference/r2dbc.html).

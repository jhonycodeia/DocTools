# Single Active Consumer

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/queue/SingleActiveExercise.java) · [Configuración común](../CONFIGURAR.md)

Tener una réplica de consumidor lista para asumir el trabajo de la activa.

## Configuración

`lab.single-active` quorum con `x-single-active-consumer=true`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/single-active" -Method Post -ContentType 'application/json' -Body '{"text":"aplicar en secuencia"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=single-active") |
    Where-Object messageId -eq $envio.id
```

Arranca dos workers y publica varias tareas. Management muestra el consumidor activo. Detén ese worker y publica otra tarea para observar la promoción del suplente. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
QueueBuilder.durable("lab.single-active").quorum().singleActiveConsumer().build();
```

El archivo enlazado arriba contiene los imports y el contexto completo. Escala con varias colas o particiones si cada recurso necesita un solo procesador activo. Una caída todavía puede provocar redelivery. Para efectos estrictamente secuenciales considera prefetch 1 e idempotencia.


[Referencia oficial](https://www.rabbitmq.com/docs/consumers)

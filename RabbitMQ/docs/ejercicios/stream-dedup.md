# Deduplicación de productor Stream

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/stream/DeduplicationExercise.java) · [Configuración común](../CONFIGURAR.md)

Reintentar una publicación con la misma identidad de productor y secuencia.

## Configuración

`lab.stream.dedup`. `key` nombra al productor y `number` es publishing ID positivo. Consumidor desde `next`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/stream-dedup" -Method Post -ContentType 'application/json' -Body '{"text":"evento original","key":"producer-demo-01","number":1}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=stream-dedup") |
    Where-Object messageId -eq $envio.id
```

Publica dos veces el mismo número y nombre. RabbitMQ confirma ambos y el consumidor observa una sola entrada nueva. Publica 2 y aparecerá otra. Para repetir la práctica escoge un nombre nuevo. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
try (var producer = environment.producerBuilder().stream(STREAM).name(name).build()) {
    var message = producer.messageBuilder().publishingId(publishingId)
            .addData(payload).build();
    producer.send(message, confirmation -> procesarConfirmacion(confirmation));
}
```

El archivo enlazado arriba contiene los imports y el contexto completo. Usa un solo escritor por nombre y stream. Conserva una secuencia creciente en almacenamiento durable. Tras reinicio, consulta `getLastPublishingId()` y reenvía los pendientes con su ID original. No reutilices el ID con otro contenido. Para efectos del consumidor sigue usando idempotencia.


[Referencia oficial](https://rabbitmq.github.io/rabbitmq-stream-java-client/stable/htmlsingle/#message-deduplication)

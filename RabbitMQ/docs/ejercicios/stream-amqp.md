# Cola Stream mediante AMQP 0-9-1

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/stream/AmqpStreamExercise.java) · [Configuración común](../CONFIGURAR.md)

Usar un log retenido desde una aplicación Spring Rabbit existente.

## Configuración

`lab.stream.amqp` con tipo `stream` y retención de 7 días. Puerto 5672. Factory dedicada con prefetch 20 y argumento `x-stream-offset=first`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/stream-amqp" -Method Post -ContentType 'application/json' -Body '{"text":"evento retenido mediante amqp"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=stream-amqp") |
    Where-Object messageId -eq $envio.id
```

Verás el offset en el journal. Reinicia la JVM: la suscripción desde `first` vuelve a leer eventos retenidos. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
QueueBuilder.durable(STREAM).stream().withArgument("x-max-age", "7D").build();
container.setConsumerArguments(Map.of("x-stream-offset", "first"));
```

El archivo enlazado arriba contiene los imports y el contexto completo. Copia [la factory AMQP Stream](../../src/main/java/dev/rabbithq/lab/stream/AmqpStreamConfiguration.java) junto con el ejercicio. Activa ACK y prefetch en el consumidor. Explora el cliente nativo si necesitas tracking en broker y deduplicación de productor.


[Referencia oficial](https://www.rabbitmq.com/docs/streams)

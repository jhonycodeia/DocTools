# Conexiones AMQP y ciclo de vida de los canales

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/rabbit/AmqpConnectionsExercise.java) · [Configuración común](../CONFIGURAR.md)

Abre una conexión TCP autenticada y dos canales AMQP 0-9-1 sobre ella. Un canal declara la cola clásica `lab.amqp.connections` y se cierra. El canal que sigue abierto publica un mensaje persistente y espera el confirm del broker. Después se cierran el canal de publicación y la conexión.

| Nivel | Qué verás en el ejercicio |
| --- | --- |
| Conexión | Una sesión con vhost, usuario, heartbeat negociado y nombre `lab-amqp-connections-<id>` |
| Canal de topología | Un número de canal y una declaración de cola. Se cierra antes de publicar |
| Canal de publicación | Otro número de canal, publisher confirm y devolución si falta destino |
| Canal del consumidor | Un canal gestionado por Spring en el worker, que confirma la entrega cuando termina el listener |

## Configurar y ejecutar

Usa el broker local y las variables `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_VHOST`, `RABBITMQ_USERNAME` y `RABBITMQ_PASSWORD` de la [guía de arranque](../CONFIGURAR.md). El ejemplo toma el cliente AMQP configurado por Spring para abrir la conexión física de práctica. Si arrancas dos JVM, ejecuta el `POST` en el productor y consulta las observaciones en el worker.

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/amqp-connections" -Method Post -ContentType 'application/json' -Body '{"text":"publicar tras cerrar el canal de topología"}'
$envio.detail
(Invoke-RestMethod "$api/api/labs/observations?exercise=amqp-connections") |
    Where-Object messageId -eq $envio.id
```

El recibo muestra los dos números de canal, el heartbeat y el cierre de la conexión. El registro del consumidor conserva el nombre de la conexión que publicó. Ese nombre se transporta como header de la práctica. En Management, **Connections** lista sesiones TCP y **Channels** muestra sus canales. Para inspeccionar las sesiones de larga vida de Spring, ejecuta:

```powershell
docker exec rabbitmq rabbitmqctl list_connections name peer_host peer_port channels timeout
docker exec rabbitmq rabbitmqctl list_channels connection number consumer_count messages_unacknowledged
```

La conexión de esta práctica dura lo que tarda una petición HTTP. Para publicar desde un servicio reutiliza la fábrica y el caché de conexiones y canales de Spring, como en [Classic](classic.md). Los delivery tags pertenecen al canal que hizo la entrega. Prueba cómo se usan con [ACK y NACK manuales](channel.md).

## Fragmento para copiar

```java
try (var connection = client.newConnection("publicador-ejemplo");
        var publisher = connection.openChannel().orElseThrow()) {
    try (var topology = connection.openChannel().orElseThrow()) {
        topology.queueDeclare(QUEUE, true, false, false, Map.of("x-queue-type", "classic"));
    }
    publisher.confirmSelect();
    publisher.basicPublish("", QUEUE, true, properties, body);
    publisher.waitForConfirmsOrDie(5000);
}
```

Copia también del archivo Java el tratamiento de `basic.return`. El confirm describe la responsabilidad del broker por la publicación. El consumer ACK describe el procesamiento de una entrega.

[Conexiones RabbitMQ](https://www.rabbitmq.com/docs/connections) · [Canales AMQP](https://www.rabbitmq.com/docs/channels)

# Channel, delivery tag y ACK manual

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/queue/ChannelExercise.java) · [Configuración común](../CONFIGURAR.md)

Confirmar después de aplicar un efecto y decidir si reencolar un rechazo.

## Configuración

`lab.channel` classic. Listener `ackMode = "MANUAL"`. Prefetch configurado en YAML.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/channel" -Method Post -ContentType 'application/json' -Body '{"text":"aplicar un cambio"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=channel") |
    Where-Object messageId -eq $envio.id
```

El detalle mostrará `ack manual; canal=..., deliveryTag=...`. Repite con `{"text":"rechazar"}` para observar NACK con `requeue=false` y los datos del canal correspondiente. Esta cola descarta ese rechazo porque carece de DLX. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

En [Conexiones AMQP](amqp-connections.md) puedes abrir dos canales en la misma conexión y cerrar uno antes de publicar en el otro. En este ejercicio los canales pertenecen al listener de Spring. Un tag solo identifica una entrega dentro del canal que la recibió.

## Fragmento para copiar

```java
channel.basicAck(deliveryTag, false);
// Alternativa en la rama de rechazo definitivo
channel.basicNack(deliveryTag, false, false);
```

El archivo enlazado arriba contiene los imports y el contexto completo. Confirma en el mismo canal que recibió la entrega. Con `multiple=false` se confirma solo el tag actual. Spring gestiona y reutiliza canales. En clientes de bajo nivel evita compartir el mismo canal entre hilos y ajusta `basicQos` al trabajo real.

En RabbitMQ 4.3 y posteriores, usa `basicReject(tag, true)` cuando el rechazo con requeue deba contar para `delivery-limit` de una cola quorum. Un `basicNack(tag, false, true)` incrementa el contador de adquisiciones y permite devolver la entrega sin aumentar el contador de fallos. [Semántica de los rechazos](https://www.rabbitmq.com/docs/nack)


[Referencia oficial](https://www.rabbitmq.com/docs/confirms)

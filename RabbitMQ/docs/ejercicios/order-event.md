# Evento de negocio, JSON y proyecciones

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/event/OrderEventExercise.java) · [Configuración común](../CONFIGURAR.md)

Representar el hecho de que se creó un pedido con contrato versionado.

## Configuración

`lab.events.exchange` topic. Routing key `order.created.v1`. Dos colas independientes, `lab.events.fulfillment` quorum y `lab.events.analytics` classic.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/order-event" -Method Post -ContentType 'application/json' -Body '{"text":"Pedido de tres unidades","key":"order-123"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=order-event") |
    Where-Object messageId -eq $envio.id
```

Busca el mismo id en ambas colas. El payload JSON incluye `eventId`, `version`, `occurredAt`, `orderId` y `description`. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
var event = OrderCreated.create("order-123", descripcion);
amqp.publish(EXCHANGE, "order.created.v1", event.eventId(), json.writeValueAsString(event),
        builder -> builder.setContentType("application/json").setType("order.created.v1"));
```

El archivo enlazado arriba contiene los imports y el contexto completo. Versiona la semántica del evento. Haz cambios compatibles agregando campos opcionales. Para una versión incompatible crea una clave nueva y migra los consumidores. Evalúa outbox cuando el evento debe acompañar un cambio SQL real.


[Referencia oficial](https://www.rabbitmq.com/docs/exchanges)

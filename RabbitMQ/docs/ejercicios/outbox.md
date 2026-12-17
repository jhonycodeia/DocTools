# Transactional outbox e inbox en PostgreSQL

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/event/OutboxExercise.java) · [Configuración común](../CONFIGURAR.md)

Confirmar cambios del negocio y eventos en la misma transacción y deduplicar el efecto del consumidor.

## Configuración

Perfil `outbox`. Base `rabbitmq_lab`. Cola quorum `lab.outbox.events` y DLQ `lab.outbox.dead`. Relay programado y bloqueos `FOR UPDATE SKIP LOCKED`.

Primero completa [la configuración de PostgreSQL](../CONFIGURAR.md#4-postgresql-opcional) y arranca el JAR con `--spring.profiles.active=outbox`. El esquema vive en [outbox.sql](../../src/main/resources/db/outbox.sql).

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/outbox" -Method Post -ContentType 'application/json' -Body '{"text":"pedido y evento en un commit","key":"order-789"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=outbox") |
    Where-Object messageId -eq $envio.id
```

La respuesta llega como `persistido`. El relay publica, marca `published_at` y el consumidor registra `proyección persistida`. Consulta las tablas para verificar la transacción. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```sql
SELECT event_id, payload FROM lab_outbox WHERE published_at IS NULL
ORDER BY created_at, event_id LIMIT 1 FOR UPDATE SKIP LOCKED;
```

El archivo enlazado arriba contiene los imports y el contexto completo. La demo mantiene la transacción del relay abierta durante confirm y procesa una fila por tick. Distribuye relays con `SKIP LOCKED`. Para mayor volumen evalúa lotes, leases o CDC, métricas de backlog, limpieza y migraciones de esquema. Una caída antes de marcar `published_at` permite duplicados. Inbox y proyección forman un commit con clave única por evento.


### Inspección del estado en PostgreSQL

```powershell
docker exec postgres-db psql -U myuser -d rabbitmq_lab -c 'SELECT event_id, published_at FROM lab_outbox ORDER BY created_at DESC LIMIT 5;'
docker exec postgres-db psql -U myuser -d rabbitmq_lab -c 'SELECT event_id, order_id FROM lab_order_projection LIMIT 5;'
```

Prueba de redelivery. Guarda un evento, busca su `event_id` y vuelve a publicar el JSON original con la misma propiedad AMQP `message_id` en `lab.outbox.events` desde Management. Selecciona `type=order.created.v1` y `content_type=application/json`. El registro debe contener `duplicado omitido` y seguirá existiendo una sola fila de proyección para ese id. Los mensajes inválidos se envían a la DLQ.

[Referencia oficial](https://www.rabbitmq.com/docs/reliability)

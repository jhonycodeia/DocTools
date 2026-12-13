# Datos, concurrencia y eventos

[Arranque](../README.md) · [Arquitectura](arquitectura.md) · [Ejercicios](ejercicios.md)

## H2 y Redis

Catálogo y Pedidos arrancan con bases H2 en memoria y semillas reproducibles. Las operaciones SQL parametrizadas viven en los adaptadores JDBC. El SQL de Catálogo cubre agregaciones, JOIN, orden, paginación, `HAVING`, ranking con ventanas y subconsulta. En Pedidos, el reporte de ventas usa el historial de líneas y conserva los importes confirmados. [SQL de Catálogo](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/infraestructura/jdbc/JdbcCatalogReportStore.java) · [SQL de Pedidos](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/infraestructura/JdbcPedidosStore.java).

El perfil `redis` usa `localhost:6379` de forma predeterminada. Usa `SPRING_DATA_REDIS_HOST` y `SPRING_DATA_REDIS_PORT` para otra ubicación. Redis comparte cuota, datos de catálogo y la caché de reclamos idempotentes de checkout. La restricción única y el registro de la compra viven en H2. La caché de reclamos se actualiza después de confirmar y un fallo de esta caché permite consultar la fuente de verdad. [Caché de checkout](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/infraestructura/CheckoutCacheConfiguration.java).

## Checkout y actualizaciones concurrentes

Checkout valida y consolida líneas, registra la clave idempotente por cliente y la huella de la solicitud, reserva disponibilidad de la oferta, guarda la compra y añade el evento en una transacción. Si una reserva falla, la transacción deshace las reservas previas y el reclamo. La misma clave con los mismos datos recupera el pedido marcado `replayed`. Reutilizarla con otros datos devuelve `IDEMPOTENCY_CONFLICT`. Los cambios de estado y ajustes de inventario comparan la versión esperada al escribir. [CheckoutService](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/aplicacion/CheckoutService.java) · [OrderStatusService](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/aplicacion/OrderStatusService.java).

## Outbox y Kafka

El outbox comparte la transacción de Pedidos. Un publicador lee eventos sin confirmar hacia Kafka en secuencia y marca cada envío tras recibir el acuse del broker. Un fallo de publicación deja pendiente el evento. El intervalo de reintento se configura con `pedidos.kafka.flush-delay`, que usa `PT2S` por defecto. Un fallo entre el acuse y la marca puede duplicar la entrega. Deduplica por `orderId` y `sequence`. H2 conserva esos datos durante la vida del proceso. [Publicador y consumidor Kafka](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/infraestructura/KafkaOrderEvents.java).

Configura `KAFKA_BOOTSTRAP_SERVERS` si el broker difiere de `localhost:9092`, y `PEDIDOS_KAFKA_TOPIC` si quieres aislar tus ejercicios del topic `doctools.pedidos.eventos.v1`. El contrato JSON usa `orderId`, `sequence`, `occurredAt`, `kind` y los datos por variante. La clave de partición es el ID del pedido. Las conexiones consultan el outbox en su cursor y pueden acelerarse con los avisos de Kafka. El flujo local funciona también con el perfil Kafka desactivado.

```powershell
java -jar servicios/pedidos/target/pedidos-1.0.0-SNAPSHOT.jar --spring.profiles.active=redis,kafka
```

## Suscripciones

Abre una terminal WebSocket con `npx wscat`. Usa las credenciales de demostración en el handshake.

```powershell
$auth = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes('cliente:cliente-local'))
npx wscat -c ws://127.0.0.1:8082/graphql -s graphql-transport-ws -H "Authorization: Basic $auth"
```

Envía `{"type":"connection_init"}` y espera `connection_ack`. Luego pega una de estas líneas completas.

```json
{"id":"eventos","type":"subscribe","payload":{"query":"subscription Observar($cursor: Long!) { orderEvents(filter: {afterSequence: $cursor}) { __typename sequence orderId kind ... on OrderPlaced { totalCents } ... on OrderStatusChanged { status version } } }","variables":{"cursor":0}}}
```

```json
{"id":"estado","type":"subscribe","payload":{"query":"subscription Estado($id: ID!) { orderStatusChanged(orderId: $id, afterSequence: 1) { sequence orderId previousStatus status version } }","variables":{"id":"o-demo"}}}
```

`eventos` reproduce el `PLACED` inicial de `o-demo` con secuencia `1`. Para producir un evento vivo, ejecuta `CambiarEstado` por HTTP como `admin` con `{"input":{"orderId":"o-demo","expectedVersion":0,"status":"PAID"}}`. La conexión de `cliente` puede recibir lo relativo a sus pedidos. Guarda la mayor `sequence` aplicada y úsala como `afterSequence` al reconectar. Omitir el cursor comienza desde el estado actual. Envía `{"id":"eventos","type":"complete"}` para terminar esa suscripción. [Documentos completos](../contratos/operaciones/publicas/suscripciones.graphql) · [Implementación del flujo](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/aplicacion/OrderEventService.java).

## Resiliencia del proveedor de envíos

`TarifaPorPeso` obtiene `shippingEstimateCents` por Federation. Pedidos usa un cálculo local por defecto. Si defines `PEDIDOS_TARIFAS_BASE_URL`, llama `GET /quotes?weightGrams=...`, cuyo contrato responde `{"cents":600}`. El proveedor usa 500 ms de conexión y 750 ms de lectura. Resilience4j abre el circuito cuando los fallos superan la política configurada. El campo nullable queda indisponible y el pedido sigue siendo consultable. [Configuración de resiliencia](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/infraestructura/ShippingConfiguration.java) · [Caso de uso](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/aplicacion/ShippingQuoteService.java).

# Operación, políticas y seguridad

[Volver al banco de conocimiento](../README.md)

## Inspeccionar topología y salud

```powershell
docker exec rabbitmq rabbitmq-diagnostics -q status
docker exec rabbitmq rabbitmqctl list_vhosts
docker exec rabbitmq rabbitmqctl list_exchanges -p lab name type durable
docker exec rabbitmq rabbitmqctl list_bindings -p lab source_name destination_name routing_key arguments
docker exec rabbitmq rabbitmqctl list_queues -p lab name type messages_ready messages_unacknowledged consumers
docker exec rabbitmq rabbitmqctl list_channels name number consumer_count messages_unacknowledged prefetch_count
docker exec rabbitmq rabbitmq-streams list_stream_connections conn_name vhost port heartbeat subscriptions client_properties
docker exec rabbitmq rabbitmq-streams list_stream_consumers -p lab
docker exec rabbitmq rabbitmq-streams list_stream_publishers -p lab
curl.exe -fsS http://127.0.0.1:15692/metrics
```

| Observación | Qué revisar |
| --- | --- |
| `messages_ready` crece | Capacidad de los consumidores, lag, errores de arranque y routing |
| `messages_unacknowledged` crece | Worker bloqueado, prefetch, latencia de DB y ACK manual |
| Cola sin tráfico | Vhost, exchange, routing key de publicación y binding exacto |
| `PRECONDITION_FAILED` al declarar | Tipo, durabilidad y argumentos se deben corresponder con el recurso que ya existe |
| `ACCESS_REFUSED` | Separa las expresiones configure, write y read. Consulta `list_permissions -p lab` |
| `NO_ROUTE` / HTTP 422 | Exchange existente sin destinatarios finales. Revisa binding o alternate exchange |
| Stream arranca pero no conecta al consumir | El cliente usa direcciones y puertos anunciados por el líder o sus réplicas |
| Carga o disco alto | Observa alarmas, backlog, tamaño de payload, retención y capacidad de confirmación |

[Monitoreo](https://www.rabbitmq.com/docs/monitoring) · [Prometheus](https://www.rabbitmq.com/docs/prometheus) · [Conexiones Stream](https://www.rabbitmq.com/docs/stream-connections)

Los ejercicios [Conexiones AMQP](ejercicios/amqp-connections.md) y [Conexiones Stream](ejercicios/stream-connections.md) generan tráfico real para practicar estos comandos.

## Políticas

Una política normal aplica la definición seleccionada por tipo, prioridad y regex a recursos del vhost. RabbitMQ aplica solo una política normal por recurso. Una operator policy impone guardas y puede coexistir con una normal. Los argumentos explícitos del cliente pueden prevalecer sobre políticas normales según la propiedad. Para parámetros numéricos restringidos por una operator policy suele aplicar el límite más estricto. Usa políticas para ajustes que esperas modificar en operación y argumentos para propiedades inmutables como `x-queue-type`.

### Ejercicio operativo con max-length

Abre el productor sin consumidores. Aplica una política solo sobre `lab.classic`, publica cuatro mensajes distintos y revisa el recuento en la cola. Con `drop-head` quedarán hasta tres mensajes listos.

```powershell
docker exec rabbitmq rabbitmqctl set_policy -p lab --priority 5 --apply-to classic_queues limite-clasica '^lab[.]classic$' '{"max-length":3,"overflow":"drop-head"}'
docker exec rabbitmq rabbitmqctl list_policies -p lab
docker exec rabbitmq rabbitmqctl list_queues -p lab name policy arguments messages_ready
docker exec rabbitmq rabbitmqctl clear_policy -p lab limite-clasica
```

Ejemplos de configuración por tipo. Aplica los valores sobre recursos propios con regex acotadas.

| Uso | Tipo | Claves |
| --- | --- | --- |
| TTL y límites de trabajo | Classic o quorum según soporte | `message-ttl`, `max-length`, `overflow` |
| Dead lettering | Cola de trabajo | `dead-letter-exchange`, `dead-letter-routing-key` |
| Entregas reiteradas | Quorum | `delivery-limit` |
| Dead lettering con confirmación interna | Quorum | `dead-letter-strategy=at-least-once` con `overflow=reject-publish` y DLX definido |
| Retención | Stream | `max-age`, `max-length-bytes` |
| Ubicación inicial de líder | Cola replicada | `queue-leader-locator` |

La cola de espera del ejercicio retry usa TTL y DLX explícitos para copiar la topología completa en una clase. En producción migra esos ajustes a políticas para actualizarlos sin redeclarar cada cola. Una DLQ de negocio necesita métricas, capacidad y una forma controlada de reprocesar. Conserva el identificador original y verifica que el reenvío no se vuelva a dirigir a una ruta de fallo permanente.

[Políticas](https://www.rabbitmq.com/docs/policies) · [DLX](https://www.rabbitmq.com/docs/dlx) · [TTL](https://www.rabbitmq.com/docs/ttl) · [Quorum](https://www.rabbitmq.com/docs/quorum-queues)

## Seguridad

### Vhost y permisos

El ejemplo usa un usuario dedicado sin etiquetas administrativas. Su permiso `configure` se acota a `lab.*`, mientras `write` y `read` cubren recursos `lab.*` y el exchange por defecto `amq.default`. Los roles operativos usan credenciales separadas. En producción define un vhost por dominio operativo o entorno y aplica regex específicas para cada aplicación.

| Acceso | Uso |
| --- | --- |
| configure | Declarar o eliminar los recursos permitidos |
| write | Publicar a un exchange, escribir en un stream o cumplir permisos de determinados bindings |
| read | Consumir o acceder a recursos de origen según el comando |
| Etiquetas de Management | Controlar acceso a la UI y sus capacidades de administración |
| Topic permissions | Acotar routing keys para operaciones soportadas sobre exchanges topic |

```powershell
docker exec rabbitmq rabbitmqctl list_users
docker exec rabbitmq rabbitmqctl list_permissions -p lab
docker exec rabbitmq rabbitmqctl list_user_permissions rabbit-lab
```

En producción crea la topología con un principal de aprovisionamiento. Da permiso de publicación sobre exchanges concretos y permiso de lectura sobre las colas propias. Para publicar al exchange por defecto, revisa que la autorización cubra el destino requerido y prefiere exchanges de aplicación si necesitas acotar el permiso. El binding y el dead lettering tienen comprobaciones adicionales del origen y destino. Verifica los permisos con comandos de prueba y revisa el log del broker. Evita entregar credenciales administrativas a servicios.

### TLS y secretos

- El broker de laboratorio escucha en loopback y usa transporte local sin TLS. Conserva la API HTTP en loopback durante la práctica.
- En producción configura TLS en AMQP y Stream, valida la cadena de confianza y el nombre del servidor. Usualmente se habilitan 5671 para AMQPS y 5551 para Stream TLS.
- En Spring, configura `spring.rabbitmq.ssl.enabled=true`, `validate-server-certificate=true` y `verify-hostname=true` bajo `spring.rabbitmq.ssl`. Usa un SSL bundle de Spring o un truststore configurado para la CA. En Stream activa `STREAM_TLS=true` y confía en la CA con el truststore de JVM o un `SslContext` Netty configurado.
- Los hosts que el broker anuncia para Stream deben coincidir con los SAN del certificado. Usa DNS resoluble para todos los nodos y reserva el balanceo transparente para una topología configurada con el resolver del cliente.
- Genera contraseñas por entorno, usa un gestor de secretos, rota credenciales y documenta la actualización de las conexiones. Protege la API de Management, métricas y comunicaciones entre nodos.
- Mantén RabbitMQ en un parche con soporte. Habilita solo plugins utilizados y aplica alertas de autenticación y de recursos.

Ejemplo de `rabbitmq.conf` para clientes que validan el certificado del broker y se autentican con usuario y contraseña. Monta los PEM desde tu almacén de secretos y adapta el DNS a los nombres del certificado.

```ini
listeners.tcp = none
listeners.ssl.default = 5671
stream.listeners.tcp = none
stream.listeners.ssl.1 = 5551
stream.advertised_tls_host = rabbitmq.interno.example
ssl_options.certfile = /run/secrets/rabbit_server.pem
ssl_options.keyfile = /run/secrets/rabbit_server_key.pem
ssl_options.cacertfile = /run/secrets/rabbit_ca.pem
ssl_options.verify = verify_peer
ssl_options.fail_if_no_peer_cert = false
```

Para exigir mTLS configura `ssl_options.fail_if_no_peer_cert = true` y entrega un certificado y su llave privada a cada cliente. Verifica los listeners configurados con `rabbitmq-diagnostics listeners` y prueba la cadena y el nombre del certificado desde la red del cliente.

[Control de acceso](https://www.rabbitmq.com/docs/access-control) · [TLS](https://www.rabbitmq.com/docs/ssl) · [TLS entre nodos](https://www.rabbitmq.com/docs/clustering-ssl) · [Cliente Stream y TLS](https://rabbitmq.github.io/rabbitmq-stream-java-client/stable/htmlsingle/#enabling-tls)

## Plugins y prácticas complementarias

| Plugin | Qué practicar después | Referencia |
| --- | --- | --- |
| Management | Navegar por vhost, bindings, consumidores, exchanges y colas | [Management](https://www.rabbitmq.com/docs/management) |
| Prometheus | Alertar sobre backlog, consumer capacity, discos y confirmaciones | [Prometheus](https://www.rabbitmq.com/docs/prometheus) |
| Event exchange | Crear una cola de operador, enlazar a `amq.rabbitmq.event` con `queue.created` y observar solo las propiedades que necesitas | [Event Exchange](https://www.rabbitmq.com/docs/event-exchange) |
| Consistent hash | En Management, crear exchange `x-consistent-hash` y enlazar colas con keys de peso `1`. Publicar la misma routing key y observar asignación estable mientras la topología permanece fija | [Consistent Hash Exchange](https://www.rabbitmq.com/docs/consistent-hash-exchange) |
| Shovel / Federation | Mover mensajes entre brokers o extender topología con enlaces administrados | [Shovel](https://www.rabbitmq.com/docs/shovel) · [Federation](https://www.rabbitmq.com/docs/federation) |

El event exchange registra cambios administrativos del broker. Para contratos de aplicación publica tus propios [eventos de negocio](ejercicios/order-event.md) y usa un [stream](ejercicios/stream-replay.md) si requieres replay.

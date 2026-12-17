# Conexiones del protocolo RabbitMQ Stream

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/stream/StreamConnectionsExercise.java) · [Configuración común](../CONFIGURAR.md)

Observa cómo el cliente nativo conecta a un punto de entrada, obtiene la topología y abre conexiones para publicar o consumir. Este ejercicio usa `lab.stream.connections` y un `Environment` identificado por proceso. Spring lo cierra al apagar la JVM junto con los recursos que administra.

| Elemento | Función |
| --- | --- |
| Bootstrap | Dirección inicial configurada en `STREAM_HOST` y `STREAM_PORT` |
| Locator | Conexión usada para solicitar metadatos. Esta práctica pide un locator y 30 segundos de heartbeat |
| Dirección anunciada | Host y puerto que el broker devuelve para los nodos que alojan el stream |
| Conexión de datos | Permite publicar o consumir en la topología devuelta. El publicador busca al líder por defecto. El consumidor puede usar una réplica disponible o al líder |
| `AddressResolver` | Recibe la dirección elegida por el cliente. El ejemplo la registra y la devuelve tal cual |

## Configurar y ejecutar

El Compose local activa `rabbitmq_stream` y publica el puerto `5552` en loopback. El broker anuncia `localhost` para que las JVM que corren en la máquina host puedan resolverlo. Usa el vhost y credenciales del laboratorio. Mantén `LAB_STREAMS=true`. Para TLS configura el puerto correspondiente, `STREAM_TLS=true` y una CA de confianza según la [guía de operación](../OPERACION.md#seguridad).

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/stream-connections" -Method Post -ContentType 'application/json' -Body '{"text":"publicación por el protocolo Stream"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=stream-connections") |
    Where-Object messageId -eq $envio.id
```

El recibo identifica el entorno del productor. La observación muestra el mismo id de mensaje, el offset y el entorno del consumidor. En los logs busca `stream-connections ambiente=... bootstrap=...` y `destino=...`. Con dos JVM podrás ver identificadores de proceso diferentes. Mientras estén activas, consulta las conexiones del broker:

```powershell
docker exec rabbitmq rabbitmq-streams list_stream_connections conn_name vhost port heartbeat subscriptions client_properties
docker exec rabbitmq rabbitmq-streams list_stream_publishers -p lab
docker exec rabbitmq rabbitmq-streams list_stream_consumers -p lab
```

Busca `lab-stream-connections-` en las propiedades de cliente. `list_stream_connections` lista sesiones del protocolo Stream, que puede multiplexar productores o suscripciones en sus conexiones. Para observar el protocolo AMQP 0-9-1 usa [Conexiones AMQP](amqp-connections.md).

## Fragmento para copiar

```java
var builder = Environment.builder().host(host).port(port)
        .virtualHost(vhost).username(username).password(password)
        .id("mi-proyeccion-stream").requestedHeartbeat(Duration.ofSeconds(30))
        .locatorConnectionCount(1);

try (var environment = builder.addressResolver(address -> {
    log.info("Destino Stream {}:{}", address.host(), address.port());
    return address;
}).build()) {
    // Crea productores y consumidores dentro del ciclo de vida del Environment.
}
```

Si el bootstrap es alcanzable pero el productor falla al crearse, compara el destino que aparece en el log con las direcciones y puertos accesibles desde la JVM. Ajusta `stream.advertised_host`, `stream.advertised_port` o sus equivalentes TLS al mover el cliente a Docker o a otro host. Para un clúster usa direcciones accesibles de los nodos y varios locators según la topología. El Compose de quorum funciona como práctica de AMQP. Para estudiar conexiones con varios nodos Stream habilita el plugin y configura el descubrimiento en cada nodo.

[Conexiones del protocolo Stream](https://www.rabbitmq.com/docs/stream-connections) · [Cliente Java Stream](https://rabbitmq.github.io/rabbitmq-stream-java-client/stable/htmlsingle/#understanding-connection-logic)

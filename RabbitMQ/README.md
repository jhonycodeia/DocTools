# Laboratorio RabbitMQ con Spring Boot 4

Banco de conocimiento en español con **23 ejercicios ejecutables**. Cada práctica enlaza el archivo Java que declara su topología, publica y procesa el mensaje. El laboratorio usa un broker RabbitMQ 4.x local y añade PostgreSQL únicamente para la práctica de outbox.

| Empieza por | Qué encontrarás |
| --- | --- |
| [Configurar, iniciar y probar](docs/CONFIGURAR.md) | Docker, Java, Maven, credenciales, pruebas unitarias y de integración |
| [Conceptos y arquitectura](docs/CONCEPTOS.md) | Modelo mental, tipos de cola, garantías, sistemas distribuidos y estructura de paquetes |
| [Operación y seguridad](docs/OPERACION.md) | Políticas, permisos, TLS, diagnóstico, Prometheus y plugins |
| [Clúster de tres nodos](docs/ejercicios/cluster.md) | Leader, followers, mayoría, recuperación y ejercicios de failover |

## Primer mensaje en cinco minutos

1. Sigue [la configuración local](docs/CONFIGURAR.md#1-broker-rabbitmq-local). Usa Java 25 y exporta las variables del usuario del laboratorio.
2. Ejecuta estas órdenes desde la raíz del repositorio.

```powershell
.\mvnw.cmd clean verify
java -jar target/rabbitmq-lab-1.0.0.jar
```

3. En otra terminal, publica y consulta el resultado.

```powershell
$api = 'http://127.0.0.1:8080'
$body = @{ text = 'Preparar pedido 123' } | ConvertTo-Json -Compress
$envio = Invoke-RestMethod "$api/api/labs/classic" -Method Post -ContentType 'application/json' -Body $body
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=classic") |
    Where-Object messageId -eq $envio.id
```

La publicación devuelve HTTP 202 y un `id`. Busca ese mismo identificador en el registro del consumidor. La entrega es asíncrona y puede aparecer después de la primera consulta. En [Management](http://localhost:15672) selecciona el vhost `lab` para inspeccionar colas, mensajes listos y mensajes pendientes de ACK.

## Árbol de navegación

```text
RabbitMQ/
├── README.md                         Banco de conocimiento e índice
├── docker-compose.yml                Broker local con plugins y puertos
├── docker-compose.cluster.yml        Clúster adicional de tres nodos
├── pom.xml + mvnw + mvnw.cmd         Maven Wrapper y dependencias
├── .env.example + .gitignore         Variables, credenciales y exclusiones
├── docs/
│   ├── CONFIGURAR.md                 Arranque, perfiles y pruebas
│   ├── CONCEPTOS.md                  RabbitMQ y arquitectura del laboratorio
│   ├── OPERACION.md                  Políticas, seguridad, plugins y diagnóstico
│   └── ejercicios/                  Una guía por práctica
├── scripts/
│   ├── configurar-rabbitmq.ps1       Vhost y permisos
│   ├── configurar-postgres.ps1       Base opcional de outbox
│   └── probar-integracion.ps1        Dos JVM contra los servicios locales
└── src/
    ├── main/java/dev/rabbithq/lab/
    │   ├── application/              Catálogo, puerto de entrada y observaciones
    │   ├── http/                     Adaptador HTTP de prueba
    │   ├── rabbit/                   Conexiones AMQP, publicación, confirms y returns
    │   ├── queue/                    Colas, ACK, prioridad y consumidor activo
    │   ├── exchange/                 Tipos de exchange, bindings y routing
    │   ├── reliability/              DLX, reintentos y TTL
    │   ├── stream/                   AMQP y protocolo nativo Stream
    │   └── event/                    Eventos de negocio y outbox/inbox
    ├── main/resources/               Configuración y esquema SQL
    └── test/java/dev/rabbithq/lab/    Pruebas unitarias
```

## Catálogo de ejercicios

| Área | Práctica | Cuándo usarla |
| --- | --- | --- |
| Colas | [Classic](docs/ejercicios/classic.md) | Repartir tareas en un broker sin replicación por cola |
| Colas | [Quorum](docs/ejercicios/quorum.md) | Replicar la cola en un clúster y sobrevivir a la pérdida de una minoría |
| Colas | [Channel, ACK y NACK](docs/ejercicios/channel.md) | Controlar cuándo el consumidor confirma o rechaza una entrega |
| Conexiones | [Conexión AMQP y canales](docs/ejercicios/amqp-connections.md) | Usar dos canales sobre una conexión TCP y observar su cierre |
| Colas | [Priority](docs/ejercicios/priority.md) | Procesar primero mensajes urgentes que aún están listos |
| Colas | [Single Active Consumer](docs/ejercicios/single-active.md) | Tener un consumidor activo por cola con otro en espera |
| Routing | [Direct y mandatory return](docs/ejercicios/direct.md) | Enrutar por coincidencia exacta y detectar claves sin destino |
| Routing | [Topic](docs/ejercicios/topic.md) | Suscribirse a familias de eventos mediante patrones |
| Routing | [Fanout](docs/ejercicios/fanout.md) | Entregar una copia a cada sistema suscrito |
| Routing | [Headers](docs/ejercicios/headers.md) | Enrutar según atributos del mensaje con `all` o `any` |
| Routing | [Alternate exchange](docs/ejercicios/alternate.md) | Conservar mensajes sin coincidencia para inspección |
| Fiabilidad | [Dead Letter Exchange y DLQ](docs/ejercicios/dlx.md) | Aislar rechazos y examinar la causa distribuida en `x-death` |
| Fiabilidad | [Retry queue](docs/ejercicios/retry.md) | Reintentar con espera y presupuesto acotado |
| Fiabilidad | [TTL](docs/ejercicios/ttl.md) | Expirar mensajes fuera de su ventana de validez |
| Streams | [Cola stream por AMQP](docs/ejercicios/stream-amqp.md) | Leer un log con el cliente AMQP y elegir offset inicial |
| Streams | [Conexiones del protocolo Stream](docs/ejercicios/stream-connections.md) | Ver bootstrap, descubrimiento de nodos, locators y conexiones de datos |
| Streams | [Retención y replay](docs/ejercicios/stream-replay.md) | Releer eventos históricos dentro de la ventana retenida |
| Streams | [Offset tracking](docs/ejercicios/stream-offset.md) | Reanudar una proyección desde un checkpoint |
| Streams | [Super stream y particiones](docs/ejercicios/super-stream.md) | Repartir carga por clave con orden por partición |
| Streams | [Deduplicación de productor](docs/ejercicios/stream-dedup.md) | Reenviar después de un fallo con un publishing ID estable |
| Streams | [Filtrado Stream](docs/ejercicios/stream-filter.md) | Leer categorías específicas reduciendo transferencia |
| Eventos | [Evento de negocio](docs/ejercicios/order-event.md) | Publicar un contrato versionado para varios servicios |
| Eventos | [Transactional outbox e inbox](docs/ejercicios/outbox.md) | Guardar el cambio y el evento de forma atómica y tolerar duplicados |
| Operación | [Políticas](docs/OPERACION.md#políticas) · [Clúster](docs/ejercicios/cluster.md) · [Permisos y TLS](docs/OPERACION.md#seguridad) | Administrar RabbitMQ por fuera del código de negocio |

## Plantilla mínima para adaptar a otra aplicación

En el `pom.xml` de Spring Boot 4.2 agrega este starter para AMQP 0-9-1. Usa el BOM de Boot para alinear Spring Rabbit, el cliente AMQP y Jackson.

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-rabbitmq</artifactId>
</dependency>
```

```yaml
spring:
  rabbitmq:
    host: localhost
    virtual-host: ${RABBITMQ_VHOST:lab}
    username: ${RABBITMQ_USERNAME}
    password: ${RABBITMQ_PASSWORD}
    publisher-confirm-type: correlated
    publisher-returns: true
    template:
      mandatory: true
    listener:
      simple:
        prefetch: 10
        default-requeue-rejected: false
```

```java
@Configuration(proxyBeanMethods = false)
class BillingMessaging {
    @Bean
    Queue billingQueue() {
        return QueueBuilder.durable("lab.billing.tasks").quorum().build();
    }

    @RabbitListener(queues = "lab.billing.tasks")
    void process(Message message) {
        // Valida y aplica el efecto de forma idempotente.
        // Spring envía el ACK cuando el método retorna con éxito.
    }
}
```

Inyecta `RabbitTemplate` para el envío. Copia [AmqpSupport.java](src/main/java/dev/rabbithq/lab/rabbit/AmqpSupport.java) para manejar `messageId`, timeout, confirm y devolución mandatory. Copia un ejercicio completo cuando requieras su topología, con los imports, el listener y el código que publica. Los nombres `lab.*` coinciden con los permisos del vhost de práctica. En un servicio nuevo ajusta conjuntamente los nombres y las expresiones de permisos.

## Contrato HTTP de práctica

| Método y ruta | Uso |
| --- | --- |
| `GET /api/labs` | Enumera ejercicios habilitados por perfil |
| `POST /api/labs/{id}` | Acepta JSON con `text` y campos opcionales `key`, `option`, `number` |
| `GET /api/labs/observations?exercise={id}` | Devuelve las últimas observaciones de esa JVM con id, origen y detalle |
| `GET /actuator/health` | Estado de la aplicación y conexión AMQP |
| `GET /actuator/health/readiness` | Señal de arranque completo de Spring Boot |

`text` admite hasta 2048 caracteres y es obligatorio. Un publish válido devuelve 202. Una clave sin ruta en `direct` devuelve 422. Los ejercicios Stream requieren el plugin de protocolo nativo y el puerto 5552, salvo `stream-amqp` que usa 5672. La observación en memoria conserva hasta 300 registros por proceso. La retención de Streams y las tablas de outbox tienen persistencia propia.

## Fuentes primarias

- [Spring Boot 4.2 y sus starters de mensajería](https://docs.spring.io/spring-boot/4.2/reference/messaging/amqp.html)
- [RabbitMQ y su documentación](https://www.rabbitmq.com/docs)
- [Guía del cliente Java de RabbitMQ Stream](https://rabbitmq.github.io/rabbitmq-stream-java-client/stable/htmlsingle/)
- [Exchanges y garantías de publicación](https://www.rabbitmq.com/docs/exchanges) · [Confirmaciones y ACK](https://www.rabbitmq.com/docs/confirms)

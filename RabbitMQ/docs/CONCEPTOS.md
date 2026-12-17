# Conceptos y arquitectura

[Volver al banco de conocimiento](../README.md)

## Del productor al consumidor

```mermaid
flowchart LR
    P[Producer] -->|Publica con routing key y headers| E[Exchange]
    E -->|Evalúa bindings| Q[Queue o stream]
    Q -->|Entrega con prefetch o créditos| C[Consumer]
    E -.->|Confirm o return| P
    C -.->|ACK AMQP o checkpoint Stream| Q
```

| Término | Qué es | Ejercicio |
| --- | --- | --- |
| Broker / nodo | RabbitMQ recibe, enruta y sirve mensajes. Un nodo es un proceso RabbitMQ con identidad Erlang | [Clúster](ejercicios/cluster.md) |
| Vhost | Espacio de nombres aislado con permisos por usuario, exchanges y colas propias | [Configurar](CONFIGURAR.md#1-broker-rabbitmq-local) |
| Connection | Sesión TCP autenticada de larga vida | [Conexiones AMQP](ejercicios/amqp-connections.md) · [Conexiones Stream](ejercicios/stream-connections.md) |
| Channel | Canal lógico AMQP dentro de la conexión. Los delivery tags y confirms pertenecen a ese canal | [Channel](ejercicios/channel.md) |
| Producer | Publica payload y propiedades. El productor AMQP publica a un exchange | [Classic](ejercicios/classic.md) |
| Message | Bytes de negocio más metadatos como `message_id`, `content_type`, `type` y headers | [Eventos](ejercicios/order-event.md) |
| Exchange | Recibe cada publicación y calcula los destinos mediante bindings | [Direct](ejercicios/direct.md) |
| Binding | Une un exchange con un destino e indica una regla según el tipo de exchange | [Topic](ejercicios/topic.md) |
| Routing key | Clave que envía el productor para esa publicación | [Direct](ejercicios/direct.md) |
| Binding key | Valor o patrón configurado en un binding de direct/topic | [Topic](ejercicios/topic.md) |
| Queue | Almacena trabajo y distribuye entregas entre consumidores. Al confirmar, el broker puede retirar ese trabajo | [Quorum](ejercicios/quorum.md) |
| Consumer | Suscripción que recibe trabajo. El ACK confirma que el efecto se completó | [Channel](ejercicios/channel.md) |
| Stream | Log append-only con lectura por offset y retención por segmento | [Replay](ejercicios/stream-replay.md) |
| Policy | Regla del broker por vhost, expresión regular, tipo y prioridad | [Operación](OPERACION.md#políticas) |

El exchange por defecto tiene nombre vacío en `basic.publish`. Cada cola queda enlazada con su nombre como routing key. Para publicar a un exchange propio debes declarar el exchange, cada cola y los bindings. Configura esos recursos antes de enviar el primer mensaje.

## Escoger el recurso

| Propiedad | Classic | Quorum | Stream |
| --- | --- | --- | --- |
| Modelo | Cola de trabajo | Cola de trabajo replicada con Raft | Log de eventos retenido |
| Consumo | El ACK retira el trabajo | El ACK retira el trabajo | Leer y hacer checkpoint deja el log disponible para otros |
| Alta disponibilidad | Una cola en un nodo | Mayoría de miembros activos | Líder con réplicas dentro de un clúster; cada partición es un stream |
| Orden | FIFO de entrada con efectos del prefetch, redelivery, prioridad y concurrencia | FIFO de entrada con efectos de concurrencia y redelivery | Orden por offset en cada partición |
| Replay | Diseña un registro externo o una DLQ con redrive | Diseña un registro externo o una DLQ con redrive | Navega por `first`, `last`, `next`, offset o timestamp |
| Cliente del ejercicio | AMQP 0-9-1 | AMQP 0-9-1 | Puerto 5672 para AMQP 0-9-1 o 5552 para Stream nativo |

[Colas](https://www.rabbitmq.com/docs/queues) · [Quorum](https://www.rabbitmq.com/docs/quorum-queues) · [Streams](https://www.rabbitmq.com/docs/streams)

## Garantías y asincronía

| Concepto | Implicación operativa |
| --- | --- |
| Persistencia | Una cola durable conserva su topología. Un mensaje persistente y un publisher confirm son necesarios para saber que el broker asumió el envío |
| Publisher confirm | El broker confirma o rechaza una publicación. Una publicación sin ruta también puede obtener ACK del broker |
| Mandatory return | Si la publicación tiene `mandatory=true` y ningún destino final, el broker devuelve el mensaje. Correlaciona el return y el confirm |
| Consumer ACK | Confirma una entrega al broker tras completar el efecto. Cerrar el canal con mensajes sin ACK permite redelivery |
| Timeout ambiguo | El broker puede haber guardado el mensaje. Repetir con identidad estable requiere consumidores idempotentes |
| At-least-once | El mismo evento puede llegar varias veces. Protege el efecto mediante un identificador y una restricción única o una escritura idempotente |
| Orden | Con varios consumidores puedes ver efectos fuera de orden. Si se requiere orden por agregado, usa clave de partición o controla concurrencia y secuencia |
| Contrapresión | `prefetch` AMQP y créditos Stream limitan lo que llega a un cliente. Ajusta según el tiempo de proceso, memoria y tamaño de mensaje |
| Retry | Reintenta fallos transitorios con espera y límite. Envía rechazos terminales a una DLQ para inspección y redrive controlado |
| Outbox | Escribe el cambio del dominio y el evento en la misma transacción. El relay publica y actualiza el estado con confirm |
| Correlación | Usa `message_id` para identidad, `correlation_id` para relacionar operaciones, y propagación de trazas para seguir una operación entre servicios |
| Eventos | Mantén el nombre, versión, instante y datos del hecho. Diseña consumidores tolerantes a campos nuevos y define una migración para cambios incompatibles |

[Fiabilidad](https://www.rabbitmq.com/docs/reliability) · [Confirms y ACK](https://www.rabbitmq.com/docs/confirms) · [Consumers](https://www.rabbitmq.com/docs/consumers)

### Caída de un proceso

Cuando un worker cae tras guardar un efecto y antes del ACK, el mensaje puede reaparecer. Guarda el id del evento y el efecto en la misma transacción. Cuando el productor cae después de recibir un confirm y antes de marcar la fila de outbox, el relay puede publicar otra vez con el mismo id. El ejercicio de outbox cubre ambas ventanas con el mismo contrato de identidad. Para una llamada externa, pasa una clave de idempotencia al servicio remoto o usa una outbox propia para el siguiente paso.

## Paquetes y cómo copiar una práctica

| Paquete | Responsabilidad |
| --- | --- |
| `application` | Puerto `Exercise`, catálogo y registro de observaciones. El catálogo depende del contrato |
| `http` | Traduce JSON y códigos HTTP, delega en el catálogo |
| `rabbit` | Adaptador de publicación con codificación, confirmaciones y devoluciones |
| `queue`, `exchange`, `reliability` | Topología, productor y consumidor de cada práctica AMQP |
| `stream` | Creación, ciclo de vida, protocolo nativo y ejemplos de consumo Stream |
| `event` | Contrato de negocio y persistencia opcional para outbox e inbox |

El contenedor inyecta los adaptadores por constructor. Agregar un ejercicio consiste en implementar `Exercise` y registrar una configuración Spring. El adaptador HTTP sigue delegando en el mismo puerto. Las prácticas colocan topología y handlers en el mismo archivo Java para facilitar su copia. En un servicio de negocio reutiliza el esquema de puerto y adaptadores, y deja el consumidor delgado para validar el contrato y ejecutar un caso de uso de dominio.

### Puertos y protocolos

| Puerto de host | Protocolo | Uso |
| --- | --- | --- |
| 5672 | AMQP 0-9-1 o 1.0 | El laboratorio usa 0-9-1 con Spring Rabbit. AMQP 1.0 tiene cliente y starter propios |
| 5552 | RabbitMQ Stream | Confirmación nativa, offsets, replay, filtro, super streams y deduplicación |
| 15672 | HTTP Management | UI y API operativa del broker |
| 15692 | HTTP Prometheus | Métricas del broker |
| 1883, 15675 | MQTT y Web MQTT | Integración con dispositivos y clientes web cuando el plugin está activo |
| 61613, 15674 | STOMP y Web STOMP | Clientes orientados a frames STOMP cuando el plugin está activo |

[Protocolos soportados](https://www.rabbitmq.com/docs/protocols) · [AMQP 1.0 y su starter](https://docs.spring.io/spring-boot/4.2/reference/messaging/amqp.html)

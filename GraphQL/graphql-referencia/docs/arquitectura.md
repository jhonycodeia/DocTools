# Arquitectura y límites del comercio

[Arranque](../README.md) · [Ejercicios](ejercicios.md) · [Federación](federacion.md) · [Datos y eventos](datos-y-eventos.md)

```mermaid
flowchart LR
    cliente[Cliente HTTP] --> router[Apollo Router]
    router --> catalogo[Catálogo]
    router --> pedidos[Pedidos]
    clienteWS[Cliente WebSocket] --> pedidos
    catalogo --> h2c[(H2 Catálogo)]
    pedidos --> h2p[(H2 Pedidos y outbox)]
    catalogo -. caché y cuota .-> redis[(Redis)]
    pedidos -. cuota y reclamos .-> redis
    pedidos -. publicación y avisos .-> kafka[(Kafka)]
    pedidos -. cotización HTTP opcional .-> tarifa[Proveedor de transporte]
```

**Catálogo** administra productos, marcas, categorías, relaciones y visibilidad comercial. El puerto de lectura atiende búsquedas, filtros, cursores y lotes para relaciones. El puerto de escritura aplica la validación de negocio y versiones. Un puerto de reportes concentra el SQL de agregación. [Paquete de aplicación](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/aplicacion) · [Infraestructura JDBC](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/infraestructura/jdbc).

**Pedidos** administra compras, direcciones, versiones de estado, disponibilidad reservable y reproducción de eventos. Guarda una instantánea local de la oferta para ejecutar checkout y conservar el importe confirmado. Las semillas reproducen la oferta inicial. Una edición en Catálogo y la sincronización posterior de ofertas son responsabilidades distintas. El checkout reserva unidades en el almacén de Pedidos. [Servicios](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/aplicacion) · [Esquema H2](../servicios/pedidos/src/main/resources/schema.sql).

**Plataforma** aporta autenticación, límites, escalares, resolución federada y cachés transversales. Las dos aplicaciones importan la misma configuración y conservan sus políticas por servicio. [Punto de entrada de Plataforma](../servicios/plataforma/src/main/java/com/doctools/graphql/plataforma/adaptador/configuracion/PlataformaGraphQlConfiguration.java).

## Cómo seguir una llamada

1. Spring Security autentica HTTP o el handshake WebSocket. La infraestructura GraphQL prepara el documento, aplica límites y ejecuta la operación.
2. El controlador adapta `@Argument`, `@QueryMapping`, `@MutationMapping`, `@SubscriptionMapping`, `@BatchMapping` o `@EntityMapping` al caso de uso. Valida las formas de entrada y declara autorización cuando corresponde.
3. El servicio aplica reglas y delimita la unidad de trabajo. Depende de interfaces de persistencia o de proveedores. Los registros del dominio representan hechos y valores de negocio.
4. El adaptador JDBC vuelve a asociar filas con modelos. Redis implementa una política de caché o cuota. Kafka recibe eventos confirmados por el publicador del outbox.

En términos de diseño, los puertos acotan las dependencias, los adaptadores cambian la tecnología, la implementación alternativa de cotización es una estrategia, el outbox une escritura y publicación recuperable, y el control optimista detecta actualizaciones concurrentes. La composición de GraphQL es una unión de contratos y resolución distribuida. Las transacciones de este proyecto terminan en la base H2 de su propio servicio.

## Frontera de despliegue

Los procesos, los esquemas y las credenciales de demostración están diseñados para una estación local. Compose publica el router (`4000`) y los endpoints de desarrollo de los subgrafos (`8081`, `8082`) enlazados sólo a loopback; no quedan expuestos a la red local. Para uso habitual, el cliente manda operaciones al router. Los puertos directos permiten probar un subgrafo aislado y abrir GraphiQL; Pedidos también necesita el puerto directo para la suscripción WebSocket local. H2 se reinicia con el proceso. En un despliegue persistente, el modelo requiere almacenes durables con migraciones, TLS, identidad gestionada y un mecanismo de sincronización de ofertas. Con múltiples publicadores, el outbox necesita reclamar lotes de forma exclusiva o admitir y deduplicar entregas repetidas. [Datos y eventos](datos-y-eventos.md) · [Seguridad](seguridad.md).

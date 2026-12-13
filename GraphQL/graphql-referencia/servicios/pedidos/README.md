# Pedidos

Subgrafo Spring Boot para checkout, consulta de pedidos, transiciones de estado y notificaciones.

- Puerto local `8082`. GraphiQL y HTTP GraphQL en `/graphql`. Suscripciones por WebSocket en la misma ruta.
- H2 en memoria con oferta de muestra, pedidos y outbox transaccional.
- El SDL está en `src/main/resources/graphql/pedidos.graphqls`.
- `dominio/` contiene pedidos y eventos. `aplicacion/` implementa checkout, lectura, control de versión y suscripciones. `graphql/` resuelve las operaciones y las entidades federadas. `infraestructura/` conecta JDBC, Redis, Kafka y la tarifa de envío.
- Redis y Kafka son opcionales en el modo básico. Se habilitan mediante perfiles Spring.

Continúa en [ejercicios](../../docs/ejercicios.md) y [datos y eventos](../../docs/datos-y-eventos.md).

# Apollo Federation, composición y plan de consultas

[Arranque](../README.md) · [Arquitectura](arquitectura.md) · [Ejercicios](ejercicios.md) · [Contratos y pruebas](contratos-y-pruebas.md)

Un **subgrafo** posee campos, resolvers y datos. El **supergraph SDL** agrega los metadatos de enrutamiento. El **SDL público** describe los campos que selecciona un cliente. Apollo Router carga el supergraph, calcula un plan para cada documento y organiza las peticiones de subgrafo necesarias. [Directivas de Apollo Federation](https://www.apollographql.com/docs/graphos/schema-design/federated-schemas/reference/directives).

| Directiva o mecanismo | Ejemplo de este proyecto |
| --- | --- |
| `@link` | Cada SDL enlaza Federation 2.7 e importa las directivas que usa. |
| `@key(fields: "id")` | `Product` tiene identidad común en Catálogo y Pedidos. Los resolvers de entidad reciben una representación con `__typename` e `id`. |
| `@external` | Pedidos declara `weightGrams` y `warehouseCode` como campos propiedad de otro subgrafo. |
| `@requires(fields: "weightGrams")` | `shippingEstimateCents` necesita peso. El plan lo solicita a Catálogo aunque el cliente sólo pida la tarifa. |
| `@shareable` | Catálogo acepta que otro subgrafo proporcione `Product.warehouseCode` cuando tenga un valor compatible. |
| `@provides(fields: "warehouseCode")` | `OrderLine.product` puede suministrar el código de almacén desde la instantánea que conoce Pedidos. Esta capacidad corresponde a ese camino de resolución. |
| `_service` y `_entities` | Protocolo interno generado por Federation JVM. `_service` devuelve el SDL y `_entities` resuelve representaciones. |

[SDL de Catálogo](../servicios/catalogo/src/main/resources/graphql/catalogo.graphqls) · [SDL de Pedidos](../servicios/pedidos/src/main/resources/graphql/pedidos.graphqls) · [Resolver Product en Pedidos](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/graphql/FederatedProductController.java).

## Componer y arrancar

Ejecuta `npm --prefix herramientas run componer`. El resultado se escribe en `target/federacion/supergraph.graphql` y `target/federacion/api.graphql`. El mismo listado de subgrafos está disponible para Rover. Si ejecutas Maven `clean`, vuelve a componer antes de arrancar el router.

```powershell
rover supergraph compose --config contratos/federacion/supergraph.yaml `
  --output target/federacion/supergraph-rover.graphql
router --dev --config contratos/federacion/router.yaml --supergraph target/federacion/supergraph.graphql
```

Rover puede solicitar la aceptación de la licencia ELv2 al instalar el compositor de Federation 2. El router local usa las URL declaradas en `supergraph.yaml` y admite reemplazos mediante `CATALOGO_GRAPHQL_URL` y `PEDIDOS_GRAPHQL_URL`. [Configuración de composición](../contratos/federacion/supergraph.yaml) · [Rover CLI](https://www.apollographql.com/docs/rover/commands/supergraphs).

## Leer un plan real

Ejecuta `npm --prefix herramientas run prueba:router -- --plan`. La prueba envía `Apollo-Expose-Query-Plan: true` en su segundo `PedidoFederado` y muestra las extensiones. El mismo encabezado con `dry-run` solicita un plan sin leer datos. [Prueba ejecutable](../herramientas/prueba-router.mjs) · [Exposición de planes](https://www.apollographql.com/docs/graphos/routing/observability/router-telemetry-otel/enabling-telemetry/usage-guides/debugging-subgraph-requests).

Para ver el requisito con menos ruido, selecciona `TarifaPorPeso` en [pedidos.graphql](../contratos/operaciones/publicas/pedidos.graphql). Busca los pasos `Fetch` que obtienen la identidad y el peso en Catálogo y la tarifa en Pedidos. En `PedidoFederado`, revisa cómo `Flatten` aplica la resolución de entidades dentro de `order.lines`. Para observar `@provides`, consulta `order { lines { product { id warehouseCode } } }` y revisa si el router puede satisfacer la selección sólo con Pedidos.

## Suscripción en el gateway

El flujo local se verifica directamente contra Pedidos con `graphql-transport-ws`. Apollo Router ofrece HTTP multipart para clientes y passthrough WebSocket hacia el subgrafo con GraphOS habilitado. [Fragmento de configuración para GraphOS](../contratos/federacion/suscripciones.graphos.yaml) · [Configuración oficial de suscripciones](https://www.apollographql.com/docs/graphos/routing/operations/subscriptions/configuration) · [Ejercicio WebSocket local](datos-y-eventos.md#suscripciones).

# Servicios del proyecto

| Carpeta | Responsabilidad | Entrada |
| --- | --- | --- |
| `catalogo/` | Productos, categorías, marcas, inventario y reportes GraphQL. | [Contrato del subgrafo](../contratos/federacion/supergraph.yaml) |
| `pedidos/` | Checkout, estados de pedido, eventos, Kafka y suscripciones. | [Operaciones de cliente](../contratos/operaciones/publicas/pedidos.graphql) |
| `plataforma/` | Seguridad, escalares, Federation, límites de operaciones y cachés compartidos. | [Configuración común](plataforma/src/main/java/com/doctools/graphql/plataforma/adaptador/configuracion/PlataformaGraphQlConfiguration.java) |

Cada servicio está implementado como módulo Maven bajo el agregador `graphql-referencia/pom.xml`. Catálogo y Pedidos son aplicaciones independientes. Plataforma es una biblioteca incluida por ambas. Cada subgrafo usa su propia H2 en memoria.

Lee el README del módulo antes de recorrer su código. Todos siguen la estructura Spring `src/main/java` y `src/main/resources`. El código de prueba está en `src/test/java`.

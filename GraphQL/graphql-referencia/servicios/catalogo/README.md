# Catálogo

Subgrafo Spring Boot de productos, categorías, marcas, inventario y análisis de catálogo.

- Puerto local `8081`. GraphiQL en `/graphiql` y GraphQL en `/graphql`.
- H2 en memoria. Esquema y productos de muestra en `src/main/resources/sql`.
- Contrato SDL con tipos de producto, relaciones, escalares, filtros, cursor, unión y mutaciones en `src/main/resources/graphql/catalogo.graphqls`.
- `dominio/` contiene entidades y objetos de valor. `aplicacion/` contiene consultas, escrituras y reportes. `adaptador/graphql/` conecta el SDL con los casos de uso. `infraestructura/` implementa persistencia JDBC y caché.
- Las pruebas unitarias y de integración GraphQL están en `src/test/java`.

Continúa en [ejercicios de Catálogo](../../docs/ejercicios.md).

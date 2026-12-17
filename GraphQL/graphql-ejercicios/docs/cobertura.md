# Cobertura y compatibilidad

La especificación GraphQL, GraphQL Java, Spring for GraphQL, los transportes y Federation evolucionan con calendarios independientes. Para copiar un ejercicio, comprueba dónde vive la capacidad que necesitas. Las versiones instaladas por el BOM de Spring Boot 4.2.1 son Spring for GraphQL 2.1.1 y GraphQL Java 26.2. [BOM 4.2.1](https://central.sonatype.com/artifact/org.springframework.boot/spring-boot-dependencies/4.2.1).

| Capacidad | Ejercicio y alcance |
| --- | --- |
| Query, mutation y subscription | [Lecturas, parches y flujos](ejercicios.md). |
| Tipos, listas, nulabilidad, interfaces, uniones, escalares, enums y entradas | SDL de Catálogo y casos 02–12, 21–22 y 31. |
| Variables, valores por defecto, alias, fragmentos y directivas de operación | Casos 01–05, 09–10 y 17. |
| Introspección y evolución del contrato | `__type`, `__typename`, `isOneOf`, `specifiedByURL` y campos obsoletos. |
| Resolución declarativa y registro programático | `@QueryMapping`, `@MutationMapping`, `@SubscriptionMapping`, `@SchemaMapping`, `@BatchMapping`, `RuntimeWiringConfigurer`. |
| Coerción y validación | Escalar `Fecha`, Bean Validation, `@oneOf` y errores de selección, variables o argumentos. |
| Errores parciales y nulabilidad | Consulta remota en campo nullable, error traducido con código y ruta. |
| Contexto de ejecución | Interceptor web y contexto por rama con `DataFetcherResult`. |
| Paginación y carga en lotes | Cursores con seek SQL, filtro vinculado, DataLoader explícito y `@BatchMapping`. |
| HTTP | POST, GET, método QUERY, negociación de medios, correlación y cliente síncrono. |
| WebSocket y SSE | Pulso finito, flujo de cambios y cancelación por protocolo. |
| Seguridad y límites | Basic Auth, `@PreAuthorize`, profundidad y complejidad. |
| APQ | Caché de documentos analizados de Catálogo y soporte APQ del router. |
| PostgreSQL | Flyway, unicidad, lotes JDBC y concurrencia optimista. |
| Federación | Composición, rutas entre entidades, `@key`, `@inaccessible`, `_service`, `_entities`. |
| Observabilidad | Métricas de Boot Actuator y correlación por petición. |
| `@defer` | [Ejercicio local del motor](#entrega-incremental). |
| RSocket, WebFlux, Spring Data Query by Example y Querydsl | Integraciones disponibles en Spring for GraphQL. Este proyecto ejecuta Spring MVC y JDBC. |
| Carga binaria, transacciones distribuidas, OAuth2, RSocket, `@stream`, codegen y clientes frontend | Extensiones o variantes de integración fuera del entorno ejecutado. |

La [especificación de septiembre de 2026](https://spec.graphql.org/September2026/) es independiente de los paquetes instalados. Comprueba el soporte real del parser antes de usar sintaxis de una edición reciente, como selecciones vacías o nuevas ubicaciones de directiva. Para cambiar el contrato, prueba cada documento con el motor y, si lo expones públicamente, también con el compositor y el router. [Versiones de Spring for GraphQL](https://github.com/spring-projects/spring-graphql/wiki/Spring-for-GraphQL-Versions) · [Soporte de transportes](https://docs.spring.io/spring-graphql/reference/transports.html).

## Entrega incremental

Ejecuta el ejercicio aislado de GraphQL Java:

```powershell
.\mvnw.cmd -pl servicios/catalogo '-Dtest=EntregaIncrementalTest' test
```

Documento que ejecuta la prueba:

```graphql
{
  ficha {
    titulo
    ... @defer(label: "detalle") {
      sinopsis
    }
  }
}
```

El primer resultado tiene `data.ficha.titulo` y `hasNext: true`. El segundo llega del `Publisher` incremental e incluye la etiqueta `detalle`, el campo `sinopsis` y `hasNext: false`. La entrega incremental por HTTP requiere un formato de respuesta y un cliente compatibles. WebSocket y SSE se usan en el laboratorio para operaciones `subscription`. [Resultados del motor Java](evidencias/defer.md).

`@defer` pospone un fragmento e `@stream` propone entregar partes de una lista. La prueba verifica el soporte de `@defer` del motor y la API experimental que lo habilita por ejecución. [Código del ejercicio](../servicios/catalogo/src/test/java/com/doctools/ejercicios/catalogo/EntregaIncrementalTest.java) · [RFC de entrega incremental](https://github.com/graphql/graphql-wg/blob/main/rfcs/DeferStream.md) · [GraphQL Java y defer](https://www.graphql-java.com/blog/v22-released/).

## Integraciones que puedes añadir

| Si tu aplicación usa… | Cómo encaja |
| --- | --- |
| RSocket | Expón `GraphQlRSocketHandler` mediante un controlador con `@MessageMapping` y un cliente RSocket; las suscripciones usan request-stream. |
| WebFlux | Usa el starter WebFlux y adaptadores de E/S reactivos. Un adaptador JDBC es bloqueante y requiere aislamiento si se conserva. |
| Spring Data | Valora Querydsl, Query by Example y los adaptadores de `Window` o `Slice` para simplificar la paginación de tus repositorios. |
| JWT/OAuth2 | Dale al servidor un proveedor de identidad y verifica autenticación en HTTP y en `connection_init` si se permiten campos privados por WebSocket. |
| Subida de archivos | Usa una URL firmada para transferir binarios y una mutación para registrar metadatos al terminar la subida. |
| Código de cliente | Usa `target/federacion/api.graphql` y tus documentos seleccionados como entrada a GraphQL Code Generator o a un generador de Java que se adapte a tu cliente. |

[Spring for GraphQL con Spring Data](https://docs.spring.io/spring-graphql/reference/data.html) · [Clientes Spring for GraphQL](https://docs.spring.io/spring-graphql/reference/client.html).

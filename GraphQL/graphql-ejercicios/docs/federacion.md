# Supergrafo y sistemas distribuidos

Apollo Router expone un grafo principal y coordina los subgrafos. Catálogo resuelve libros y autores. Reseñas resuelve comentarios y extiende `Libro` usando el mismo identificador `id`. Los servicios se pueden probar de forma directa. [Introducción a Apollo Federation](https://www.apollographql.com/docs/graphos/schema-design/federated-schemas/federation/overview).

## Componer

Con Node 24 y npm, ejecuta desde la raíz del proyecto:

```powershell
npm --prefix herramientas ci
npm --prefix herramientas run componer
```

El compositor une los SDL de cada servicio y produce:

| Archivo | Consumidor |
| --- | --- |
| `target/federacion/api.graphql` | Clientes, generadores de tipos y validación del contrato público. |
| `target/federacion/supergraph.graphql` | Router, con propietarios de campos y URL de subgrafos. |

Una regla de composición fallida interrumpe el script. Examina el mensaje con el subgrafo, tipo o campo. Después de cambiar el SDL, recompón y reinicia el router para que use el contrato nuevo.

## Arrancar

Inicia Catálogo y Reseñas en terminales independientes según [configuración](configuracion.md). Con la distribución local de Apollo Router Core 2.19.2, ejecuta:

```powershell
router --config federacion/router.yaml --supergraph target/federacion/supergraph.graphql
```

En Windows, puedes usar la ruta a `router.exe` si la herramienta no está en `PATH`. En Docker Desktop, arranca cada JAR con `--server.address=0.0.0.0` para escuchar las conexiones de `host.docker.internal`. Luego ejecuta:

```powershell
docker compose --profile federacion up -d router
```

Usa interfaces y puertos accesibles solo dentro de tu entorno de práctica. `CATALOGO_GRAPHQL_URL` y `RESENAS_GRAPHQL_URL` ajustan los destinos del router. Para ejecutar la comprobación, las mismas variables pueden indicar a Node dónde están los procesos.

## Probar ambos sentidos

```powershell
curl.exe -sS http://127.0.0.1:4090/graphql -H 'Content-Type: application/json' --data-binary '@peticiones/26-federacion.json'
curl.exe -sS http://127.0.0.1:4090/graphql -H 'Content-Type: application/json' --data-binary '@peticiones/27-federacion-inversa.json'
```

```graphql
query LibroFederado {
  libro(por: {id: "l-01"}) {
    id
    titulo
    autor { nombre }
    resenas { estrellas comentario }
  }
}
```

El router primero recupera el libro y su clave en Catálogo. Luego pasa una representación con `__typename: "Libro"` e `id` a Reseñas mediante `_entities`. Reseñas usa `@EntityMapping("Libro")` y el resolver `@BatchMapping` para obtener los comentarios. El router ensambla los campos y devuelve un solo JSON. La consulta inversa empieza en Reseñas y completa el título en Catálogo. [Captura Catálogo a Reseñas](evidencias/http.md#26-federacion) · [Captura inversa](evidencias/http.md#27-federacion-inversa).

```mermaid
sequenceDiagram
    participant C as Cliente
    participant R as Apollo Router
    participant L as Catálogo
    participant S as Reseñas
    C->>R: libro { titulo resenas { estrellas } }
    R->>L: libro { id titulo __typename }
    L-->>R: Libro l-01 y título
    R->>S: _entities con Libro l-01
    S-->>R: Reseñas de l-01
    R-->>C: Data combinada
```

## Contratos y propiedad de datos

- `@key(fields: "id")` establece la clave de entidad. Catálogo devuelve el libro; Reseñas puede construir su representación local con esa clave.
- `@inaccessible` mantiene ejercicios internos, como correlación y el cliente HTTP directo, disponibles en el subgrafo y fuera de la API pública.
- `_service { sdl }` expone el contrato de un subgrafo a herramientas de composición. `_entities` es una entrada de infraestructura. [Petición de entidades](../peticiones/25-entidades.json).
- El compositor fijado necesita la declaración explícita de `@oneOf`. La validación del input ocurre en Catálogo. En la API federada generada por esta versión, la anotación `@oneOf` no se publica al cliente.
- Las escrituras públicas en Catálogo requieren Basic Auth. El router propaga `Authorization` al subgrafo propietario. El flujo SSE y WebSocket del laboratorio se abre directamente con Catálogo.
- Las entidades cruzan servicios mediante claves. Cada equipo puede evolucionar sus tablas y casos de uso detrás de los campos que posee.

## Fallos parciales y distribución

El ejercicio [cliente remoto](../peticiones/23-cliente-remoto.json) llama a Reseñas desde Catálogo mediante `HttpSyncGraphQlClient`. Esta alternativa permite ver el tiempo de espera y el tratamiento del error en Java. Reseñas dispone de un segundo para establecer conexión y dos para una lectura. Con Reseñas apagado, se conserva el título de Catálogo y `totalResenasRemotas` vale `null`. El código `DEPENDENCIA_NO_DISPONIBLE` y el `path` permiten reaccionar a ese campo. [Captura de la caída](evidencias/error-parcial.md).

El evento de cambio en el laboratorio viaja dentro del proceso que escribió el libro. Para varias réplicas, persiste un evento con ID en la misma transacción de la escritura y publícalo mediante un outbox. Deduplica por ID en consumidores y registra posición si necesitas reanudar. Para comandos que se reintentan tras una respuesta perdida, define una clave de idempotencia con alcance y expiración. La restricción de ISBN de este ejercicio protege la identidad del libro y la versión protege cambios concurrentes.

Un despliegue puede aplicar autorización en el router y también en cada servicio propietario. Propaga un contexto de trazas coherente y no uses la correlación de ejemplo como autorización. Revisa timeouts del router, límites por operación, control de conexiones y restricciones de acceso de los subgrafos al diseñar el entorno.

Federation incluye directivas adicionales con semántica de planificación, entre ellas `@shareable`, `@external`, `@requires`, `@provides`, `@override` y `@interfaceObject`. Este contrato ejercita propiedad de entidad, clave, expansión y visibilidad. [Referencia de directivas Apollo](https://www.apollographql.com/docs/graphos/schema-design/federated-schemas/reference/directives).

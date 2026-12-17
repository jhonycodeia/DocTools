# Índice de ejercicios

Lee los ejercicios en orden la primera vez. Cada archivo JSON contiene el documento GraphQL, su nombre y las variables. Puedes copiar los bloques separados desde [operaciones para GraphiQL](operaciones.md). Para reutilizar un resolver, abre el código enlazado y conserva la declaración equivalente del SDL. El [manual de peticiones](peticiones.md) explica cURL, Postman y credenciales.

## Lectura, tipos y ejecución

### 01 Primera consulta y valor predeterminado

Ejecuta dos campos en una misma query. `bienvenido` usa el valor por defecto del SDL.

- Implementación. [`@QueryMapping`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ConsultasGraphQl.java) · [`DataFetcher` manual](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/infraestructura/configuracion/ConfiguracionGraphQl.java)
- Petición a Catálogo (8091). [01-inicio.json](../peticiones/01-inicio.json)
- Respuesta real. [Ver captura](evidencias/http.md#01-inicio)

### 02 Selección, variable `ID!` y fecha

Pide solo `id`, `titulo` y `publicado`. Cambia `id` a `l-02`.

- Implementación. [Consulta](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ConsultasGraphQl.java) · [Escalar](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/EscalarFecha.java)
- Petición a Catálogo (8091). [02-variables.json](../peticiones/02-variables.json)
- Respuesta real. [Ver captura](evidencias/http.md#02-variables)

### 03 Alias, fragmento, `@include` y `@skip`

Lee dos libros bajo nombres distintos. Invierte las variables booleanas y compara las claves presentes.

- Implementación. [Resolver `libro`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ConsultasGraphQl.java)
- Petición a Catálogo (8091). [03-alias-fragmentos.json](../peticiones/03-alias-fragmentos.json)
- Respuesta real. [Ver captura](evidencias/http.md#03-alias-fragmentos)

### 04 Entrada `@oneOf` por ISBN

Envía `{isbn: ...}` y luego `{id: ...}`.

- Implementación. [`BuscarLibro`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ConsultasGraphQl.java) · [SDL](../servicios/catalogo/src/main/resources/graphql/catalogo.graphqls)
- Petición a Catálogo (8091). [04-oneof-isbn.json](../peticiones/04-oneof-isbn.json)
- Respuesta real. [Ver captura](evidencias/http.md#04-oneof-isbn)

### 05 Validación de `@oneOf`

Envía ambos campos. Prueba también el objeto vacío o un `null` explícito y observa el error anterior al resolver.

- Implementación. [SDL](../servicios/catalogo/src/main/resources/graphql/catalogo.graphqls)
- Petición a Catálogo (8091). [05-oneof-invalido.json](../peticiones/05-oneof-invalido.json)
- Respuesta real. [Ver captura](evidencias/http.md#05-oneof-invalido)

### 06 Conexión de estilo Relay

Solicita un resultado y guarda `pageInfo.endCursor`. `edges` incluye un cursor por elemento.

- Implementación. [Conexión](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ConexionLibros.java)
- Petición a Catálogo (8091). [06-pagina.json](../peticiones/06-pagina.json)
- Respuesta real. [Ver captura](evidencias/http.md#06-pagina)

### 07 Navegación con `after`

Cambia `after` por el cursor anterior. Sigue hasta que `hasNextPage` sea falso. El contrato pagina hacia delante.

- Implementación. [Ventana de búsqueda](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/aplicacion/ConsultarCatalogo.java)
- Petición a Catálogo (8091). [07-siguiente-pagina.json](../peticiones/07-siguiente-pagina.json)
- Respuesta real. [Ver captura](evidencias/http.md#07-siguiente-pagina)

### 08 Enum y filtro de lista

Usa `FICCION` y `TECNOLOGIA`. El cursor queda asociado al filtro de la petición original.

- Implementación. [Consulta parametrizada](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/infraestructura/datos/CatalogoPostgres.java)
- Petición a Catálogo (8091). [08-filtro.json](../peticiones/08-filtro.json)
- Respuesta real. [Ver captura](evidencias/http.md#08-filtro)

### 09 Interfaz y fragmento inline

`nodo` puede ser `Autor` o `Libro`. Selecciona `id` directamente y `nombre` en el fragmento.

- Implementación. [`TypeResolver`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/infraestructura/configuracion/ConfiguracionGraphQl.java)
- Petición a Catálogo (8091). [09-interface.json](../peticiones/09-interface.json)
- Respuesta real. [Ver captura](evidencias/http.md#09-interface)

### 10 Unión de resultados

Cambia el ID por `a-01`. Usa `__typename` para decidir qué fragmento leer.

- Implementación. [Búsqueda de resultado](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ConsultasGraphQl.java)
- Petición a Catálogo (8091). [10-union.json](../peticiones/10-union.json)
- Respuesta real. [Ver captura](evidencias/http.md#10-union)

### 11 Directiva SDL `@mayusculas`

Compara el resolver original con el campo que envuelve la directiva.

- Implementación. [`SchemaDirectiveWiring`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/DirectivaMayusculas.java)
- Petición a Catálogo (8091). [11-directiva-servidor.json](../peticiones/11-directiva-servidor.json)
- Respuesta real. [Ver captura](evidencias/http.md#11-directiva-servidor)

### 12 Introspección, `@deprecated`, `@specifiedBy` e `isOneOf`

Lee metadatos del contrato. `nombre` sigue disponible para clientes antiguos.

- Implementación. [SDL](../servicios/catalogo/src/main/resources/graphql/catalogo.graphqls)
- Petición a Catálogo (8091). [12-introspeccion.json](../peticiones/12-introspeccion.json)
- Respuesta real. [Tipos y campos obsoletos](evidencias/http.md#12-introspeccion)
- Metadatos adicionales. [Petición de escalar](../peticiones/12a-escalar-introspeccion.json) · [Respuesta](evidencias/http.md#12a-escalar-introspeccion) · [Petición de entrada](../peticiones/12b-oneof-introspeccion.json) · [Respuesta](evidencias/http.md#12b-oneof-introspeccion).

Envía cada consulta de metadatos por separado. GraphQL Java limita la repetición de __type dentro de la misma operación.

### 13 Relación anidada y N+1

Pide autores de varios libros. El resolver recibe el lote y consulta todos los autores a la vez.

- Implementación. [`@BatchMapping`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ConsultasGraphQl.java)
- Petición a Catálogo (8091). [13-batchmapping.json](../peticiones/13-batchmapping.json)
- Respuesta real. [Ver captura](evidencias/http.md#13-batchmapping)

### 14 DataLoader manual y caché por petición

Pide la relación alternativa. El cargador deduplica claves de autor dentro de la ejecución.

- Implementación. [Registro de DataLoader](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/infraestructura/configuracion/CargadoresCatalogo.java)
- Petición a Catálogo (8091). [14-dataloader-explicito.json](../peticiones/14-dataloader-explicito.json)
- Respuesta real. [Ver captura](evidencias/http.md#14-dataloader-explicito)

### 15 Cabecera, `GraphQLContext` y contexto local

Envía `X-Correlacion: consulta-001`. Compara la raíz normal con la rama de `vistaLibro` poblada por `DataFetcherResult`.

- Implementación. [Interceptor](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ContextoPeticion.java) · [Contexto local](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ConsultasGraphQl.java)
- Petición a Catálogo (8091). [15-contexto.json](../peticiones/15-contexto.json)
- Respuesta real. [Ver captura](evidencias/http.md#15-contexto)

### 16 Errores de validación antes del resolver

Usa `Accept: application/graphql-response+json` y revisa qué parte de `data` aparece en la respuesta.

- Implementación. [Errores y transportes](peticiones.md#http-post)
- Petición a Catálogo (8091). [16-campo-invalido.json](../peticiones/16-campo-invalido.json)
- Respuesta real. [Ver captura](evidencias/http.md#16-campo-invalido)

### 17 Documento con varias operaciones

Cambia `operationName` a `Primera`. Luego omítelo y observa el error de selección de operación.

- Implementación. [Consulta](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ConsultasGraphQl.java)
- Petición a Catálogo (8091). [17-seleccionar-operacion.json](../peticiones/17-seleccionar-operacion.json)
- Respuesta real. [Ver captura](evidencias/http.md#17-seleccionar-operacion)

### 18 Error de ejecución con código de negocio

Pasa un cursor ilegible y observa el `path` y `extensions.codigo`.

- Implementación. [Traductor de excepciones](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ErroresGraphQl.java)
- Petición a Catálogo (8091). [18-cursor-invalido.json](../peticiones/18-cursor-invalido.json)
- Respuesta real. [Ver captura](evidencias/http.md#18-cursor-invalido)

## Escritura, transporte y distribución

### 19 Input de mutación, validación y alta

Envía Basic Auth y el cuerpo JSON. El ISBN único impide dos altas con el mismo ISBN.

- Implementación. [`@MutationMapping`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/MutacionesGraphQl.java) · [Caso de uso](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/aplicacion/EditarCatalogo.java)
- Petición a Catálogo (8091). [19-alta.json](../peticiones/19-alta.json)
- Respuesta real. [Ver captura](evidencias/http.md#19-alta)

### 20 Parche y compare-and-set

Omite `sinopsis`. Repite usando la versión anterior para obtener `CONFLICTO`.

- Implementación. [SQL de edición](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/infraestructura/datos/CatalogoPostgres.java)
- Petición a Catálogo (8091). [20-edicion-conservar.json](../peticiones/20-edicion-conservar.json)
- Respuesta real. [Ver captura](evidencias/http.md#20-edicion-conservar)

### 21 Distinguir ausente y `null`

Envía `sinopsis: null` y la versión actual para borrar la sinopsis.

- Implementación. [`ArgumentValue`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/MutacionesGraphQl.java)
- Petición a Catálogo (8091). [21-edicion-borrar.json](../peticiones/21-edicion-borrar.json)
- Respuesta real. [Ver captura](evidencias/http.md#21-edicion-borrar)

### 22 Coerción de escalar en literal

Envía el 30 de febrero. Compara con el uso de una fecha válida en la variable de alta.

- Implementación. [`Coercing`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/EscalarFecha.java)
- Petición a Catálogo (8091). [22-fecha-invalida.json](../peticiones/22-fecha-invalida.json)
- Respuesta real. [Ver captura](evidencias/http.md#22-fecha-invalida)

### 23 Cliente saliente de GraphQL

Consulta `totalResenasRemotas`, apaga Reseñas y repite. El título permanece y la relación acumula un error parcial.

- Implementación. [`HttpSyncGraphQlClient`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/infraestructura/cliente/ClienteResenas.java) · [Caída](evidencias/error-parcial.md)
- Petición a Catálogo (8091). [23-cliente-remoto.json](../peticiones/23-cliente-remoto.json)
- Respuesta real. [Ver captura](evidencias/http.md#23-cliente-remoto)

### 24 Query del segundo servicio

Consulta Reseñas directamente. Selecciona el ID de la entidad referenciada.

- Implementación. [ResenasGraphQl](../servicios/resenas/src/main/java/com/doctools/ejercicios/resenas/adaptador/graphql/ResenasGraphQl.java)
- Petición a Reseñas (8092). [24-resenas.json](../peticiones/24-resenas.json)
- Respuesta real. [Ver captura](evidencias/http.md#24-resenas)

### 25 Resolución de entidades federadas

Envía las representaciones por `_entities`. Las genera el router cuando ejecuta un plan federado.

- Implementación. [`@EntityMapping`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/ConsultasGraphQl.java)
- Petición a Catálogo (8091). [25-entidades.json](../peticiones/25-entidades.json)
- Respuesta real. [Ver captura](evidencias/http.md#25-entidades)

### 26 Consulta de Catálogo a Reseñas

Envía al router y pide los campos que poseen ambos servicios.

- Implementación. [Configuración del router](../federacion/router.yaml)
- Petición a Router (4090). [26-federacion.json](../peticiones/26-federacion.json)
- Respuesta real. [Ver captura](evidencias/http.md#26-federacion)

### 27 Consulta de Reseñas a Catálogo

Empieza en `resena`, pide su libro y recupera su título del Catálogo.

- Implementación. [Federación](federacion.md)
- Petición a Router (4090). [27-federacion-inversa.json](../peticiones/27-federacion-inversa.json)
- Respuesta real. [Ver captura](evidencias/http.md#27-federacion-inversa)

### 28 Suscripción finita y SSE

Usa `Accept: text/event-stream`. Haz la misma prueba por WebSocket.

- Implementación. [`@SubscriptionMapping`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/SuscripcionesGraphQl.java)
- Petición a Catálogo (8091), flujo. [28-pulso.json](../peticiones/28-pulso.json)
- Respuesta real. [Ver captura](evidencias/http.md#28-pulso-sse)

### 29 Suscripción de dominio por WebSocket

Sigue un ID y edítalo en otra petición. Usa el frame `complete` para detenerla.

- Implementación. [`Sinks.Many`](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/infraestructura/eventos/CanalCambios.java)
- Petición a Catálogo (8091), flujo. [29-cambio.json](../peticiones/29-cambio.json)
- Respuesta real. [Ver captura](evidencias/http.md#29-websocket)

### 30 Presupuesto de trabajo de la solicitud

Pide 20 filas y varios campos. Reduce `first` hasta que el costo quede bajo el límite.

- Implementación. [Instrumentación](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/infraestructura/configuracion/ConfiguracionGraphQl.java)
- Petición a Catálogo (8091). [30-complejidad.json](../peticiones/30-complejidad.json)
- Respuesta real. [Ver captura](evidencias/http.md#30-complejidad)

### 31 Nulabilidad y resultados normales

Compara un libro inexistente con un libro que sí existe y cuya sinopsis es `null`.

- Implementación. [Caso de uso](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/aplicacion/ConsultarCatalogo.java)
- Petición a Catálogo (8091). [31-no-encontrado.json](../peticiones/31-no-encontrado.json)
- Respuesta real. [Ver captura](evidencias/http.md#31-no-encontrado)

### 32 Validación de longitud y formato

Envía título vacío e ISBN corto con credenciales de administrador. Revisa el error de validación.

- Implementación. [`@Valid` y restricciones](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/MutacionesGraphQl.java)
- Petición a Catálogo (8091). [32-validacion-bean.json](../peticiones/32-validacion-bean.json)
- Respuesta real. [Ver captura](evidencias/http.md#32-validacion-bean)

## Ejercicios transversales

| Tema | Código y ejecución | Evidencia |
| --- | --- | --- |
| Basic Auth y autorización de campo | [Configuración](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/infraestructura/configuracion/SeguridadLocal.java) · vuelve a enviar el alta sin `-u` | [Petición sin credenciales](evidencias/http.md#19-alta-sin-credenciales) |
| Conflicto por alta duplicada | Reenvía el mismo ISBN con Basic Auth. El almacenamiento aplica la unicidad. | [ISBN duplicado](evidencias/http.md#19-alta-isbn-duplicado) |
| Conflicto por versión obsoleta | Repite la edición con el mismo `versionEsperada`. | [Versión antigua](evidencias/http.md#20-edicion-version-antigua) |
| GET y método HTTP QUERY | [Comandos](peticiones.md#http-get-y-método-query) | [HTTP GET](evidencias/http.md#33-http-get) · [HTTP QUERY](evidencias/http.md#33-http-query) |
| Mutación por GET o QUERY | Cambia el método POST. Spring responde según las reglas de cada transporte de lectura. | [GET rechazado](evidencias/http.md#34-get-mutacion) · [QUERY rechazado](evidencias/http.md#34-query-mutacion) |
| APQ | [Caché con límite](../servicios/catalogo/src/main/java/com/doctools/ejercicios/catalogo/adaptador/graphql/CacheApq.java) · [Peticiones](peticiones.md#apq-por-sha-256) | [Búsqueda](evidencias/http.md#35-apq-por-hash) · [Registro](evidencias/http.md#36-apq-registrar) · [Acierto](evidencias/http.md#37-apq-acierto) |
| PostgreSQL y Flyway | [Migración](../servicios/catalogo/src/main/resources/db/migration/V1__biblioteca.sql) · [Perfil postgres](configuracion.md#postgresql-local) | [Prueba JDBC real](evidencias/README.md) |
| Entrega incremental con `@defer` | [Prueba del motor](../servicios/catalogo/src/test/java/com/doctools/ejercicios/catalogo/EntregaIncrementalTest.java) · [Ejercicio avanzado](cobertura.md#entrega-incremental) | [Pruebas Maven](evidencias/README.md) |
| Métricas y correlación | [Actuator](http://127.0.0.1:8091/actuator/metrics) después de hacer una petición. Busca `graphql.request`, `graphql.datafetcher` y `graphql.dataloader` en la lista. | [Correlación capturada](evidencias/http.md#15-contexto) · [Métrica de consultas](evidencias/http.md#38-metrica-graphql-request) |

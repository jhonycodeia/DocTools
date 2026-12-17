# cURL, Postman y transportes

## HTTP POST

Las recetas son cuerpos JSON listos para copiar. Ejecuta desde `graphql-ejercicios`. En Bash reemplaza `curl.exe` por `curl`.

```powershell
curl.exe -sS -i http://127.0.0.1:8091/graphql -H 'Content-Type: application/json' --data-binary '@peticiones/02-variables.json'
```

En el cuerpo, `query` lleva el documento GraphQL completo, `variables` lleva el objeto JSON con valores, `operationName` elige la operación cuando hay varias y `extensions` contiene convenciones de cliente como APQ. Usa `Accept: application/graphql-response+json` para observar el estado HTTP que distingue un documento inválido de un error de resolver. Con `Accept: application/json`, varios errores de solicitud devuelven HTTP 200. Inspecciona también el JSON. [GraphQL over HTTP](https://graphql.github.io/graphql-over-http/draft/) · [Transportes de Spring](https://docs.spring.io/spring-graphql/reference/transports.html).

### Mutaciones autenticadas

```powershell
curl.exe -sS -i -u admin:admin-local http://127.0.0.1:8091/graphql -H 'Content-Type: application/json' --data-binary '@peticiones/19-alta.json'
```

La primera alta consume el ISBN de prueba en ese almacenamiento. Para repetir el alta con éxito, cambia el ISBN. Para editar, consulta `id`, `version` y `sinopsis`, y copia el par `id` y `version` en la petición de parche. Las recetas de parche usan el libro semilla `l-01` y versiones 0 y 1. Empieza con datos nuevos o adapta los valores. La evidencia automatizada usa un libro creado durante la prueba.

### En Postman

Genera la colección e impórtala con **Import**:

```powershell
node herramientas/generar-postman.mjs
```

El archivo es `target/graphql-ejercicios.postman_collection.json`. Revisa los valores de colección para `catalogo`, `resenas`, `router`, `usuario` y `clave`. También puedes crear una petición manual **POST**, seleccionar **Body → raw → JSON** y pegar cualquier archivo de `peticiones/`. Para **Authorization → Basic Auth** usa las credenciales locales de Catálogo. Para el estilo GraphQL de Postman pega solo el contenido de `query` en **Query** y el objeto **variables** en **Variables**. Si el documento tiene varias operaciones, el cuerpo JSON completo permite fijar `operationName`.

### HTTP GET y método QUERY

```powershell
curl.exe -sS -G http://127.0.0.1:8091/graphql --data-urlencode 'query={bienvenido versionApi}'
curl.exe -sS -X QUERY http://127.0.0.1:8091/graphql -H 'Content-Type: application/json' --data-binary '@peticiones/01-inicio.json'
```

GET coloca la operación y las variables en la URL. QUERY transmite el mismo cuerpo JSON de POST y define semántica de lectura segura. Envía las mutaciones por POST. Con GET, una mutación recibe 405. Con QUERY, Spring for GraphQL usa 422. En Catálogo, `spring.graphql.http.methods` registra el método y `SeguridadLocal` añade QUERY a la lista del firewall. La visibilidad de variables en registros y cachés de GET depende del despliegue. [Transportes y sus métodos HTTP](https://docs.spring.io/spring-graphql/reference/transports.html) · [Spring Security HttpFirewall](https://docs.spring.io/spring-security/reference/servlet/exploits/firewall.html).

## Suscripción por SSE

```powershell
curl.exe -sSN http://127.0.0.1:8091/graphql -H 'Content-Type: application/json' -H 'Accept: text/event-stream' --data-binary '@peticiones/28-pulso.json'
```

La conexión permanece abierta mientras el servidor emite eventos. El ejercicio de pulso entrega tres resultados y termina. Para observar cambios, envía [29-cambio.json](../peticiones/29-cambio.json) y, desde otra terminal, edita el libro que está en la variable `id`. Captura real del pulso en [evidencias HTTP](evidencias/http.md#28-pulso-sse).

## Suscripción por WebSocket

Crea una petición **WebSocket** en Postman, usa `ws://127.0.0.1:8091/graphql` y configura `Sec-WebSocket-Protocol: graphql-transport-ws` antes de conectar. Envía el mensaje de inicio y espera `connection_ack`:

```json
{"type":"connection_init"}
```

Envía la suscripción:

```json
{
  "id": "pulso-1",
  "type": "subscribe",
  "payload": {
    "operationName": "Pulso",
    "query": "subscription Pulso($cantidad: Int!) { pulso(cantidad: $cantidad) }",
    "variables": {"cantidad": 3}
  }
}
```

Cada frame `next` contiene su propio `payload.data`. El servidor envía `complete` al terminar. Para detener una suscripción viva desde el cliente envía `{"id":"pulso-1","type":"complete"}` con el identificador de esa suscripción. Para `libroCambiado`, usa el contenido de [29-cambio.json](../peticiones/29-cambio.json) dentro de `payload` y ejecuta una mutación autenticada en otra petición. El script valida ambos flujos en una sola conexión. [Captura WebSocket](evidencias/http.md#29-websocket) · [Protocolo graphql-transport-ws](https://github.com/enisdenjo/graphql-ws/blob/master/PROTOCOL.md).

## APQ por SHA-256

Una consulta persistida automática se identifica por el hash del texto exacto de `query`. Primero se envía el hash. Si el servidor responde `PersistedQueryNotFound`, reenvía exactamente ese documento con el hash. Después, el hash basta mientras la entrada esté en caché.

```powershell
$consulta = 'query Cache { bienvenido(nombre: "APQ") }'
$bytes = [System.Text.Encoding]::UTF8.GetBytes($consulta)
$hash = [System.Convert]::ToHexString([System.Security.Cryptography.SHA256]::HashData($bytes)).ToLowerInvariant()
$extension = @{ persistedQuery = @{ version = 1; sha256Hash = $hash } }
@{ extensions = $extension } | ConvertTo-Json -Depth 6 | curl.exe -sS http://127.0.0.1:4090/graphql -H 'Content-Type: application/json' --data-binary '@-'
@{ query = $consulta; extensions = $extension } | ConvertTo-Json -Depth 6 | curl.exe -sS http://127.0.0.1:4090/graphql -H 'Content-Type: application/json' --data-binary '@-'
@{ extensions = $extension } | ConvertTo-Json -Depth 6 | curl.exe -sS http://127.0.0.1:4090/graphql -H 'Content-Type: application/json' --data-binary '@-'
```

Para repetir el primer fallo de caché, reinicia el servidor o usa un documento nuevo. En Catálogo directo (8091), usa `query: "PersistedQueryMarker"` en los envíos que llevan únicamente el hash. Spring MVC exige el campo `query` y GraphQL Java reconoce ese marcador. Envía el documento GraphQL real durante el registro. APQ reduce el tamaño del cuerpo y reutiliza documentos analizados. Una lista de operaciones permitidas requiere un catálogo y una política explícita en tiempo de ejecución. [Apollo APQ](https://www.apollographql.com/docs/apollo-server/performance/apq) · [Captura APQ del router](evidencias/http.md#35-apq-por-hash) · [Captura APQ directa](evidencias/apq-directo.md).

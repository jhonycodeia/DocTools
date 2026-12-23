# API REST de mascotas

La aplicación usa Spring MVC y Tomcat embebido. Escucha en `127.0.0.1:8080` al iniciarla y en un puerto aleatorio durante las pruebas. Las mascotas empiezan en un catálogo vacío. Se pierden al reiniciar.

## Contrato HTTP

| Método y ruta | Resultado | Código |
| --- | --- | --- |
| `POST /api/mascotas` | Crea una mascota, devuelve la representación y una cabecera `Location` relativa. | 201 |
| `GET /api/mascotas` | Devuelve una lista ordenada por id. Acepta `nombre`, `especie` y `adoptada` como filtros que se combinan. | 200 |
| `GET /api/mascotas/{id}` | Devuelve una mascota. | 200 o 404 |
| `PUT /api/mascotas/{id}` | Reemplaza los cuatro campos editables de una mascota existente. | 200, 400 o 404 |
| `PATCH /api/mascotas/{id}` | Aplica las propiedades presentes en un objeto JSON parcial. | 200, 400 o 404 |
| `DELETE /api/mascotas/{id}` | Elimina la mascota. Una segunda petición encuentra el recurso ausente. | 204 o 404 |
| `HEAD` en ambas rutas | Spring MVC obtiene los metadatos correspondientes al GET y omite el cuerpo. | 200 o 404 |
| `OPTIONS` en ambas rutas | Spring MVC genera la cabecera `Allow` de cada ruta. | 200 |
| `TRACE /api/mascotas` | Tomcat rechaza TRACE. El ejercicio comprueba el rechazo. | 405 |
| `CONNECT` con destino de autoridad | La suite comprueba la respuesta de rechazo del servidor HTTP local. CONNECT pertenece a la negociación de túneles. | Rechazo HTTP |

La prueba de CONNECT envía una solicitud local desde un puente Java invocado por Karate, con un destino `host:puerto` y sin crear un túnel. TRACE se envía directamente con `method trace`. La lista de métodos se refiere a los métodos de HTTP Semantics y PATCH. El registro IANA incluye además extensiones especializadas, como WebDAV. [RFC 9110, métodos](https://www.rfc-editor.org/rfc/rfc9110.html#name-methods) · [RFC 5789, PATCH](https://www.rfc-editor.org/rfc/rfc5789) · [Registro IANA](https://www.iana.org/assignments/http-methods/http-methods.xhtml)

## Datos y errores

| Campo JSON | Contrato |
| --- | --- |
| `id` | Entero generado por el servicio. Forma parte de la respuesta. |
| `nombre` | Texto con contenido, máximo 60 caracteres. El filtro busca un fragmento sin distinguir mayúsculas. |
| `especie` | `PERRO`, `GATO`, `AVE` u `OTRA`. |
| `edad` | Entero de 0 a 100. |
| `adoptada` | Booleano. |

POST y PUT requieren los cuatro campos de entrada. PATCH conserva lo que se omite y rechaza propiedades desconocidas, valores nulos o cambios que dejan la entidad en estado inválido. Una actualización rechazada conserva la mascota anterior. `PUT` con el mismo cuerpo y el mismo id produce la misma representación.

Los errores manejados por Spring MVC usan `application/problem+json`. Los errores de Bean Validation de POST y PUT incluyen `campos`, que asocia cada propiedad a su mensaje. Las pruebas comprueban la forma de la respuesta sin depender del idioma del mensaje de Bean Validation. [Spring MVC y Problem Details](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html)

## Ejemplos de terminal

Sustituye `1` por el id que devuelve el POST. Ejecuta desde la raíz para que curl encuentre los cuerpos externos.

```powershell
curl.exe -i -H "Content-Type: application/json" --data-binary "@src/test/resources/datos/request/mascotaRequest.json" http://127.0.0.1:8080/api/mascotas
curl.exe -i http://127.0.0.1:8080/api/mascotas/1
curl.exe -i -X PUT -H "Content-Type: application/json" --data-binary "@src/test/resources/datos/request/reemplazoRequest.json" http://127.0.0.1:8080/api/mascotas/1
curl.exe -i -X PATCH -H "Content-Type: application/json" --data-binary "@src/test/resources/datos/request/adopcionRequest.json" http://127.0.0.1:8080/api/mascotas/1
curl.exe -i -X DELETE http://127.0.0.1:8080/api/mascotas/1
```

## Ejercicios Java

| Paquete | Componente | Ejercicio |
| --- | --- | --- |
| `dev.mascotas` | `MascotasApplication` | Arranque y descubrimiento de componentes. |
| `dev.mascotas.crud` | `MascotasController` | Mapeos, filtros, validación y estados HTTP. |
| `dev.mascotas.crud` | `MascotasService` | Ids atómicos, orden, filtros y actualizaciones indivisibles por id. |
| `dev.mascotas.crud` | `Mascota`, `MascotaEntrada`, `Especie` | Representación de salida, contrato de entrada y dominio. |
| `dev.mascotas.errores` | `ErroresHttp` | Respuestas Problem Details con errores por propiedad. |
| `dev.mascotas.http` | `FormatosController` | Diagnóstico didáctico de tipos de datos sobre HTTP. |

## Endpoints de formatos

| Ruta | Datos de entrada | Respuesta |
| --- | --- | --- |
| `GET /ejercicios/http/eco` | Query `etiqueta`, cabeceras `X-Ejercicio` y `X-Lab-Cliente`, cookies `modo` y `tema`. | Eco JSON y cookie `visita`. |
| `POST /ejercicios/http/formulario` | `application/x-www-form-urlencoded`. | Campos recibidos como JSON. |
| `POST /ejercicios/http/archivo` | Multipart con campos `titulo`, `tipo`, un `archivo` y un `anexo` opcional. | Nombres y tamaños. Los bytes se descartan al terminar la petición. |
| `POST /ejercicios/http/xml` | `text/xml` o `application/xml`. | Eco XML y la acción SOAP recibida, cuando se envía. |

Volver al [inicio](../README.md) o abrir el [catálogo de Karate](karate/README.md).

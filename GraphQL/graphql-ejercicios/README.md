# GraphQL Ejercicios

Banco de implementaciones de **Spring Boot 4.2.1**, **Spring for GraphQL 2.1.1**, **GraphQL Java 26.2** y **Java 25**. Cada ejercicio enlaza el código que puedes reutilizar, la petición que lo ejecuta y la respuesta capturada. El modelo es una biblioteca con dos servicios independientes.

| Quiero aprender a… | Empieza aquí |
| --- | --- |
| Instalar, compilar y arrancar | [Configuración](docs/configuracion.md) |
| Entender una consulta GraphQL desde cero | [Primera consulta](#primera-consulta) |
| Encontrar una implementación para copiar | [Catálogo de ejercicios](docs/ejercicios.md) |
| Copiar el documento GraphQL y sus variables | [Operaciones para GraphiQL](docs/operaciones.md) |
| Ejecutar cURL o importar Postman | [Peticiones y transportes](docs/peticiones.md) |
| Entender las capas y adaptar los ejemplos | [Arquitectura y árbol](docs/arquitectura.md) |
| Guardar datos y probar contra PostgreSQL | [Configuración del perfil postgres](docs/configuracion.md#postgresql-local) |
| Construir un grafo principal con subgrafos | [Federación y sistemas distribuidos](docs/federacion.md) |
| Consultar pruebas y respuestas reales | [Evidencias](docs/evidencias/README.md) |
| Revisar compatibilidad con la especificación y extensiones | [Cobertura por versión](docs/cobertura.md) |

## Primera consulta

Desde la carpeta `graphql-ejercicios`, con Java 25 disponible:

```powershell
.\mvnw.cmd -B -ntp verify
java -jar servicios/catalogo/target/catalogo-1.0.0-SNAPSHOT.jar
```

En otra terminal de la misma carpeta:

```powershell
curl.exe -sS http://127.0.0.1:8091/graphql -H 'Content-Type: application/json' --data-binary '@peticiones/02-variables.json'
```

El archivo anterior contiene este documento y una variable `id` con valor `"l-01"`:

```graphql
query LibroPorId($id: ID! = "l-01") {
  libro(por: {id: $id}) {
    id
    titulo
    publicado
  }
}
```

```json
{
  "data": {
    "libro": {
      "id": "l-01",
      "titulo": "GraphQL práctico",
      "publicado": "2025-04-03"
    }
  }
}
```

`query` es una lectura. `LibroPorId` identifica la operación. `$id` es una variable con tipo `ID!`, donde `!` exige un valor. La consulta elige qué campos recibe. Quita `publicado` y repite la consulta en [GraphiQL](http://127.0.0.1:8091/graphiql) para ver cómo cambia la respuesta. El SDL describe qué se puede pedir y Spring ejecuta el resolver del campo raíz y los resolvers de las relaciones seleccionadas.

| Término | Ejemplo |
| --- | --- |
| Query | Lee un libro por ID o por ISBN. |
| Mutation | Registra un libro o modifica su sinopsis. |
| Subscription | Recibe cambios posteriores a la conexión. |
| SDL | El contrato de tipos en los archivos `.graphqls`. |
| Resolver | Función que proporciona el valor de un campo. |
| Variable | Dato JSON separado del documento de operación. |
| Fragmento | Selección reutilizable dentro del documento. |
| Subgrafo | Servicio que posee parte del contrato federado. |
| Supergrafo | Contrato compuesto con información para enrutar al subgrafo propietario. |

## Servicios

| Proceso | Endpoint | Responsabilidad |
| --- | --- | --- |
| Catálogo | `http://127.0.0.1:8091/graphql` | Libros, autores, edición, datos y eventos. |
| Reseñas | `http://127.0.0.1:8092/graphql` | Reseñas y extensión federada de `Libro`. |
| Apollo Router | `http://127.0.0.1:4090/graphql` | Compone la respuesta pública a partir de los subgrafos. |
| Suscripciones directas | `ws://127.0.0.1:8091/graphql` o HTTP SSE | Entrega de pulsos y cambios del catálogo. |

Tomar un ejercicio suele requerir **SDL, resolver y caso de uso**. Para un escalar o una directiva también debes registrar su implementación en el cableado del esquema. Para una mutación con datos copia el puerto, el adaptador y su migración, y ajusta la autorización al servicio destino.

Versiones verificadas en el [calendario de Spring](https://spring.io/projects/), el [BOM de Spring Boot 4.2.1](https://central.sonatype.com/artifact/org.springframework.boot/spring-boot-dependencies/4.2.1) y la [referencia de Spring for GraphQL](https://docs.spring.io/spring-graphql/reference/).

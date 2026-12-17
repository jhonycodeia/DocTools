# GraphQL en DocTools

## Banco de ejercicios con Spring Boot 4.2.1

[graphql-ejercicios](graphql-ejercicios/README.md) es el punto de partida para aprender GraphQL desde cero y copiar implementaciones por tema. Usa una biblioteca como dominio para practicar consultas, mutaciones, suscripciones, paginación, DataLoader, errores, PostgreSQL y dos subgrafos federados.

- [Configuración y compilación](graphql-ejercicios/docs/configuracion.md)
- [Índice de ejercicios, código y peticiones](graphql-ejercicios/docs/ejercicios.md)
- [Respuestas y evidencias de ejecución](graphql-ejercicios/docs/evidencias/README.md)

## Aplicación GraphQL de referencia

Este repositorio contiene una aplicación de referencia con **Spring Boot 4.2, Java 25 y Spring for GraphQL**. La aplicación está organizada como un reactor Maven con tres módulos bajo `graphql-referencia/servicios`.

Empieza por este README, luego consulta el [mapa del proyecto](graphql-referencia/README.md). El [índice de ejercicios](graphql-referencia/docs/ejercicios.md) enlaza cada ejemplo con su operación y su implementación.

## Compilar en PowerShell

```powershell
cd .\graphql-referencia
.\mvnw.cmd -B -ntp clean verify
```

## Desplegar todo y probarlo con Postman

Desde la raíz del repositorio, prepara los JAR, compón el supergraph y levanta Catálogo, Pedidos y Apollo Router:

```powershell
cd .\graphql-referencia
.\mvnw.cmd -B -ntp clean verify
npm --prefix herramientas ci
npm --prefix herramientas run verificar
docker compose up --build -d
```

Envía consultas y mutaciones a `http://127.0.0.1:4000/graphql`; Apollo Router decide si necesita Catálogo (`8081`), Pedidos (`8082`) o ambos. Para las suscripciones locales, conecta Postman por WebSocket a `ws://127.0.0.1:8082/graphql`. La autenticación es Basic Auth (`cliente` / `cliente-local` o `admin` / `admin-local`); no hay endpoint de login ni token JWT.

La [guía completa de Postman y despliegue](graphql-referencia/docs/postman-y-despliegue.md) explica los requisitos, el modo Docker y el modo manual, y contiene cada operación con su nombre, tipo, endpoint, documento GraphQL, variables y credenciales.

Para ver la estructura de cada carpeta, abre los README dentro de `graphql-referencia/servicios`, `graphql-referencia/contratos`, `graphql-referencia/docs` y `graphql-referencia/herramientas`.

## GraphQL en breve

GraphQL define un contrato tipado. En cada petición eliges una operación, sus argumentos y los campos que quieres recibir. Cada campo lo resuelve el servidor. En este ejemplo, `Order` lo resuelve Pedidos y el producto relacionado lo completa Catálogo mediante Apollo Router.

### Primera consulta

1. Inicia Catálogo y Pedidos siguiendo [la guía de la aplicación](graphql-referencia/README.md#arranque-local).
2. Abre [GraphiQL de Catálogo](http://127.0.0.1:8081/graphiql) y configura `Authorization: Basic Y2xpZW50ZTpjbGllbnRlLWxvY2Fs` en **Headers**.
3. Prueba esta operación y modifica la selección de campos.

```graphql
query MiPrimerProducto($id: ID! = "p-keyboard") {
  product(by: { id: $id }) {
    id
    name
    price { amount currency }
    category { name parent { name } }
  }
}
```

`$id` es una variable. `product` es el campo raíz, `by` es su argumento y la selección anidada define qué datos devuelve. Si el documento incluye varias operaciones, indica `operationName` para elegir una. [SDL de Catálogo](graphql-referencia/servicios/catalogo/src/main/resources/graphql/catalogo.graphqls).

### Tipos que encontrarás

| GraphQL | Uso en esta referencia |
| --- | --- |
| `ID`, `String`, `Int`, `Float`, `Boolean` | Escalares incorporados. |
| `Decimal`, `Long`, `Date`, `DateTime`, `UUID`, `URL`, `JSON` | Escalares personalizados con coerción propia. |
| `enum` | Vocabulario finito como `ProductStatus`. |
| `type` e `input` | Objetos de salida y datos de entrada, incluidos inputs anidados. |
| `interface` y `union` | Campos comunes y resultados de varios tipos. Usa `__typename` y fragmentos para distinguirlos. |
| `!` y `[]` | Presencia del valor, de la lista y de los elementos. |

`[String]` permite que la lista y sus elementos sean nulos. `[String!]!` requiere la lista y cada elemento. Las entradas admiten valores predeterminados. Las consultas muestran alias, fragmentos, directivas, listas y selecciones profundas. [Ejemplos ejecutables](graphql-referencia/contratos/operaciones/publicas/catalogo.graphql).

### Lectura y escritura

Una consulta puede combinar varios campos raíz y recorrer relaciones. Las mutaciones aceptan inputs y devuelven selecciones GraphQL, igual que las consultas. Catálogo incluye alta, parche, control de versión, ajuste de inventario e importación atómica. Pedidos incluye checkout idempotente y cambios de estado. Las suscripciones de Pedidos transmiten eventos por WebSocket. [Índice de ejercicios](graphql-referencia/docs/ejercicios.md).

### Para continuar

- [Arquitectura](graphql-referencia/docs/arquitectura.md)
- [Federación y planes de Apollo Router](graphql-referencia/docs/federacion.md)
- [Seguridad, cuotas y APQ](graphql-referencia/docs/seguridad.md)
- [H2, Redis, Kafka y suscripciones](graphql-referencia/docs/datos-y-eventos.md)
- [Contratos y pruebas](graphql-referencia/docs/contratos-y-pruebas.md)

# Comercio electrónico federado con GraphQL

Catálogo y Pedidos son aplicaciones Spring Boot independientes. Apollo Router ofrece un contrato federado para combinarlas. El módulo Plataforma reúne infraestructura reutilizable y cada operación de negocio apunta a un servicio o caso de uso con pruebas cerca de su implementación.

| Componente | Desarrollo local | Implementación |
| --- | --- | --- |
| Catálogo | `127.0.0.1:8081/graphql` | [SDL](servicios/catalogo/src/main/resources/graphql/catalogo.graphqls) |
| Pedidos | `127.0.0.1:8082/graphql` y WebSocket en la misma ruta | [SDL](servicios/pedidos/src/main/resources/graphql/pedidos.graphqls) |
| Apollo Router | `127.0.0.1:4000/graphql` | [Configuración](contratos/federacion/router.yaml) |
| Plataforma | Biblioteca Maven compartida | [Configuración Java](servicios/plataforma/src/main/java/com/doctools/graphql/plataforma) |

Las carpetas principales incluyen un README propio que explica su contenido y por dónde empezar. El mapa está en [servicios](servicios/README.md), [contratos](contratos/README.md), [Federation](contratos/federacion/README.md), [operaciones](contratos/operaciones/README.md), [documentación](docs/README.md) y [herramientas](herramientas/README.md).

## Despliegue completo paso a paso

La forma más sencilla de levantar los dos subgrafos y Apollo Router es Docker Compose. Los ejemplos básicos usan H2 en memoria y no necesitan Redis ni Kafka. Para los ejercicios GraphQL, el cliente apunta al router en el puerto `4000`; el router decide si llama a Catálogo (`8081`), Pedidos (`8082`) o a ambos. Las suscripciones locales se conectan por WebSocket a Pedidos en `8082`. La [guía de Postman](docs/postman-y-despliegue.md) contiene todas las peticiones, variables, cuerpos, credenciales y destinos.

### Requisitos

- JDK 25.
- Node.js 24 LTS o posterior y npm.
- Docker Desktop o Docker Engine con Docker Compose.

Comprueba las herramientas desde PowerShell en la raíz de este repositorio:

```powershell
cd .\graphql-referencia
java -version
node --version
npm --version
docker compose version
```

### Compilar, verificar y componer el esquema

El primer comando ejecuta compilación y pruebas de los módulos Java. Luego npm instala las herramientas de composición y verificación del contrato. `npm run verificar` genera los SDL compuestos que usará el router y valida las operaciones de ejemplo.

```powershell
.\mvnw.cmd -B -ntp clean verify
npm --prefix herramientas ci
npm --prefix herramientas run verificar
```

El archivo necesario para levantar Apollo Router queda en `target/federacion/supergraph.graphql`; es generado, no debe editarse manualmente.

### Levantar los tres contenedores

```powershell
docker compose up --build -d
docker compose ps
docker compose logs -f router
```

Cuando Catálogo, Pedidos y Router estén ejecutándose, las direcciones disponibles son:

| Componente | URL | Uso |
| --- | --- | --- |
| Apollo Router | `http://127.0.0.1:4000/graphql` | Consultas y mutaciones; también operaciones federadas. Es el destino recomendado para Postman. |
| Catálogo | `http://127.0.0.1:8081/graphql` | Probar Catálogo sin pasar por el gateway. GraphiQL está en `/graphiql`. |
| Pedidos | `http://127.0.0.1:8082/graphql` | Probar Pedidos sin pasar por el gateway. GraphiQL está en `/graphiql`. |
| WebSocket de Pedidos | `ws://127.0.0.1:8082/graphql` | Suscripciones con el subprotocolo `graphql-transport-ws`. |

En Postman selecciona **Basic Auth** y usa `cliente` / `cliente-local` para operaciones ordinarias o `admin` / `admin-local` para operaciones administrativas. No hay endpoint de login ni JWT: el encabezado HTTP Basic se envía en cada petición y el router lo reenvía. Consulta [Postman y despliegue](docs/postman-y-despliegue.md) para los 18 cuerpos GraphQL y los pasos de WebSocket.

Para detener los servicios:

```powershell
docker compose down
```

H2 vive en memoria. Al recrear los contenedores, los datos modificados se pierden y se vuelven a cargar las semillas. Si modificas Java, repite `mvnw clean verify`; si modificas SDL, repite `npm --prefix herramientas run verificar`; luego recrea con `docker compose up --build -d`.

### Alternativa: iniciar los procesos manualmente

Después de compilar y componer el supergraph con los pasos anteriores, abre tres terminales desde `graphql-referencia/` y deja cada proceso corriendo:

```powershell
java -jar servicios/catalogo/target/catalogo-1.0.0-SNAPSHOT.jar
```

```powershell
java -jar servicios/pedidos/target/pedidos-1.0.0-SNAPSHOT.jar
```

Instala el [binario oficial de Apollo Router 2.19.2](https://github.com/apollographql/router/releases/tag/v2.19.2) y ejecuta:

```powershell
router --dev --config contratos/federacion/router.yaml --supergraph target/federacion/supergraph.graphql
```

El `--dev` facilita la inspección de planes. Si no inicias el router, puedes probar cada servicio por su propio puerto, pero no las operaciones que necesitan datos de ambos subgrafos. Para validar el router y observar un plan, ejecuta en otra terminal:

```powershell
npm --prefix herramientas run prueba:router -- --plan
```

Redis y Kafka son opcionales y no los levanta el Compose básico. Se habilitan con perfiles Spring cuando los servicios Redis y Kafka ya están disponibles localmente. Revisa [datos y eventos](docs/datos-y-eventos.md) para configurarlos.

## Primera petición desde PowerShell

```powershell
$credencial = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes('cliente:cliente-local'))
$headers = @{ Authorization = "Basic $credencial"; Accept = 'application/json' }
$body = @{
  operationName = 'PedidoFederado'
  query = Get-Content -Raw -LiteralPath contratos/operaciones/publicas/pedidos.graphql
} | ConvertTo-Json -Depth 10
Invoke-RestMethod -Uri http://127.0.0.1:4000/graphql -Method Post `
  -Headers $headers -ContentType 'application/json' -Body $body |
  ConvertTo-Json -Depth 20
```

Para usar el explorador de esquemas, abre [GraphiQL de Catálogo](http://127.0.0.1:8081/graphiql) o [GraphiQL de Pedidos](http://127.0.0.1:8082/graphiql) y coloca el encabezado `Authorization` en **Headers**. Usa `cliente:cliente-local` para lecturas y pedidos propios, o `admin:admin-local` para escrituras administrativas. [Autenticación y permisos](docs/seguridad.md).

## Índice de lectura

1. [GraphQL desde cero](../README.md#graphql-en-breve)
2. [Ejercicios con enlaces al código](docs/ejercicios.md)
3. [Arquitectura y límites de cada subgrafo](docs/arquitectura.md)
4. [Composición, entidades y query planning](docs/federacion.md)
5. [Seguridad, cachés y documentos persistidos](docs/seguridad.md)
6. [H2, Redis, Kafka, suscripciones y resiliencia](docs/datos-y-eventos.md)
7. [Contratos, generación de código y pruebas](docs/contratos-y-pruebas.md)
8. [Despliegue paso a paso y todas las peticiones para Postman](docs/postman-y-despliegue.md)

Spring Boot 4.2.0 administra las versiones compatibles de Spring Framework 7.1, Spring for GraphQL 2.1, Spring Security, Spring Kafka, H2, JUnit y Mockito. Las versiones no administradas se fijan en los POM de cada módulo. [Notas oficiales de Spring Boot 4.2](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes).

## Mapa de carpetas

# Mapa de la aplicación GraphQL

## Para orientarte

```text
graphql-referencia/
├── servicios/       aplicaciones Java y biblioteca compartida
├── contratos/       SDL, operaciones de cliente y configuración de Federation
├── docs/            explicación de arquitectura y ejercicios
├── herramientas/    scripts de GraphQL, Node.js y dependencias de desarrollo
├── pom.xml          reactor Maven con los tres módulos
├── mvnw.cmd         Maven Wrapper para PowerShell
└── README.md        instalación y comandos para ejecutar el proyecto
```

- [Servicios](servicios/README.md): Catálogo, Pedidos y Plataforma. Cada módulo tiene su propio README.
- [Contratos](contratos/README.md): esquemas SDL, operaciones y configuración del router.
- [Documentación](docs/README.md): rutas de lectura por ejercicio.
- [Herramientas](herramientas/README.md): composición del supergraph, validación y generación del cliente.
- [Cómo empezar con GraphQL](../README.md#graphql-en-breve): consultas, tipos, mutaciones y suscripciones.

## Primeros comandos

Desde PowerShell, entra a `graphql-referencia` y ejecuta:

```powershell
.\mvnw.cmd -B -ntp clean verify
```

Para preparar el supergraph y verificar los documentos GraphQL, instala Node.js 24 o posterior y ejecuta:

```powershell
npm --prefix herramientas ci
npm --prefix herramientas run verificar
```

Las dependencias Maven pertenecen a los servicios Java. Las dependencias npm pertenecen únicamente a las herramientas GraphQL y viven bajo `herramientas/node_modules`. No hay una aplicación frontend en este proyecto.


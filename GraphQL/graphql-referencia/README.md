# Comercio electrónico federado con GraphQL

Catálogo y Pedidos son aplicaciones Spring Boot independientes. Apollo Router ofrece un contrato federado para combinarlas. El módulo Plataforma reúne infraestructura reutilizable y cada operación de negocio apunta a un servicio o caso de uso con pruebas cerca de su implementación.

| Componente | Desarrollo local | Implementación |
| --- | --- | --- |
| Catálogo | `127.0.0.1:8081/graphql` | [SDL](servicios/catalogo/src/main/resources/graphql/catalogo.graphqls) |
| Pedidos | `127.0.0.1:8082/graphql` y WebSocket en la misma ruta | [SDL](servicios/pedidos/src/main/resources/graphql/pedidos.graphqls) |
| Apollo Router | `127.0.0.1:4000/graphql` | [Configuración](contratos/federacion/router.yaml) |
| Plataforma | Biblioteca Maven compartida | [Configuración Java](servicios/plataforma/src/main/java/com/doctools/graphql/plataforma) |

Las carpetas principales incluyen un README propio que explica su contenido y por dónde empezar. El mapa está en [servicios](servicios/README.md), [contratos](contratos/README.md), [Federation](contratos/federacion/README.md), [operaciones](contratos/operaciones/README.md), [documentación](docs/README.md) y [herramientas](herramientas/README.md).

## Arranque local

Necesitas JDK 25. El Maven Wrapper descarga la distribución fijada y verifica su checksum. Para componer, generar el cliente TypeScript o ejecutar la prueba del gateway necesitas también Node.js 24 LTS y npm. Redis, Kafka y Docker son opcionales para los ejercicios básicos.

Desde `graphql-referencia/`, ejecuta en PowerShell. En Linux o macOS usa `sh ./mvnw` en lugar de `.\mvnw.cmd`.

```powershell
java -version
.\mvnw.cmd -B -ntp clean verify
```

Abre dos terminales con ese mismo directorio de trabajo y ejecuta un comando en cada una.

```powershell
java -jar servicios/catalogo/target/catalogo-1.0.0-SNAPSHOT.jar
```

```powershell
java -jar servicios/pedidos/target/pedidos-1.0.0-SNAPSHOT.jar
```

Activa Redis agregando `--spring.profiles.active=redis` a ambos comandos cuando Redis escuche en `localhost:6379`. Para usar también Kafka en Pedidos, usa `--spring.profiles.active=redis,kafka`. Los almacenes de verdad de los casos locales son dos bases H2 distintas, creadas y pobladas al arrancar. [Perfiles y garantías](docs/datos-y-eventos.md).

## Arranque del gateway

```powershell
npm --prefix herramientas ci
npm --prefix herramientas run verificar
router --dev --config contratos/federacion/router.yaml --supergraph target/federacion/supergraph.graphql
```

Instala el [binario oficial de Apollo Router 2.19.2](https://github.com/apollographql/router/releases/tag/v2.19.2) o usa `docker compose up --build` después de empaquetar los JAR y componer el esquema. La opción Docker levanta los dos subgrafos y el router en su propia red. Si ya tienes un router nativo escuchando en 4000, detenlo antes de activar Compose.

Ejecuta en otra terminal `npm --prefix herramientas run prueba:router -- --plan` si arrancaste el router nativo con `--dev`, o `npm --prefix herramientas run prueba:router` con Compose. La prueba consulta `o-demo`, revisa que el grafo devuelva datos de ambos subgrafos y prueba APQ.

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


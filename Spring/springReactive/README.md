# springReactive

Laboratorio de **Spring Boot 4.0.10**, **Spring WebFlux** y **Project Reactor** con Java 21. Cada controlador agrupa un ejercicio que puedes invocar por HTTP, seguir en el código y repetir con pruebas.

| Guía | Qué encontrarás |
| --- | --- |
| [Configuración y ejecución](#configuración-y-ejecución) | Java, Maven Wrapper, PostgreSQL y Docker |
| [Ruta de aprendizaje](#ruta-de-aprendizaje) | Orden sugerido y enlaces al código |
| [Petición y respuesta por ejercicio](docs/api.md) | Tabla de endpoints, parámetros, estados, cuerpos y comandos `curl` |
| [Implementación de WebFlux y Reactor](docs/implementacion.md) | Operadores, señales, anotaciones, concurrencia, R2DBC y transacciones |
| [Pruebas y carga](docs/pruebas.md) | JUnit, Mockito, StepVerifier, Karate, PostgreSQL y JMeter |
| [CloudWatch y Actuator](docs/cloudwatch.md) | Perfil AWS, métricas, permisos, panel y alarma |
| [SQS y Lambda](docs/mensajeria.md) | Publicación reactiva, procesamiento por lotes, reintentos y DLQ |
| [Desplegar y validar en AWS](docs/aws.md) | Terraform, Aurora PostgreSQL y EKS clásico con nodos EC2 y tres réplicas del microservicio |

## Configuración y ejecución

Ejecuta los comandos desde la carpeta `springReactive`. Usa **JDK 21**. El [Maven Wrapper](.mvn/wrapper/maven-wrapper.properties) descarga Maven y las dependencias en la primera ejecución.

### 1. PostgreSQL local

El ejemplo usa la base `spring_reactive`. En el entorno de este proyecto se creó en el contenedor existente `postgres-db`. Si instalas el proyecto en otro entorno, crea la base una vez con un usuario autorizado.

```powershell
docker exec postgres-db createdb -U myuser spring_reactive
```

Para PostgreSQL instalado en el host, el equivalente es `createdb -h localhost -U myuser spring_reactive`. Si ya tienes una base asignada al laboratorio, configura su nombre en `POSTGRES_DB`. El arranque aplica [schema.sql](src/main/resources/schema.sql) por R2DBC. El usuario necesita permiso para crear la tabla `lab_producto` y hacer operaciones sobre ella.

| Variable | Valor local | Uso |
| --- | --- | --- |
| `POSTGRES_HOST` | `localhost` | Anfitrión de PostgreSQL |
| `POSTGRES_PORT` | `5432` | Puerto de PostgreSQL |
| `POSTGRES_DB` | `spring_reactive` | Base del laboratorio |
| `POSTGRES_USER` | `myuser` | Usuario de desarrollo |
| `POSTGRES_PASSWORD` | `mypassword` | Contraseña de desarrollo |
| `SERVER_PORT` | `8080` | Puerto HTTP del laboratorio |
| `LAB_SERVICIOS_BASE_URL` | Vacío | Si queda vacío, WebClient usa el puerto real de la propia aplicación para invocar las dependencias simuladas |
| `SPRING_PROFILES_ACTIVE` | Vacío | Activa `cloudwatch`, `sqs` o ambos con `cloudwatch,sqs` |
| `LAB_SQS_QUEUE_URL` | Vacío | URL de la cola Standard requerida al activar `sqs` |

Los valores de desarrollo están en [application.yml](src/main/resources/application.yml). PowerShell aplica variables de entorno a los procesos que inicies desde esa sesión.

### 2. Arranque y verificación

```powershell
$env:POSTGRES_USER = 'myuser'
$env:POSTGRES_PASSWORD = 'mypassword'
.\mvnw.cmd spring-boot:run
```

En otra terminal, verifica el estado y prueba una primera composición:

```powershell
curl.exe -fsS http://localhost:8080/actuator/health
curl.exe -fsS http://localhost:8080/api/combinaciones/zip
curl.exe -fsS http://localhost:8080/api/productos
```

| Objetivo | Windows | Linux / macOS |
| --- | --- | --- |
| Arrancar | `.\mvnw.cmd spring-boot:run` | `sh ./mvnw spring-boot:run` |
| Compilar y ejecutar todas las pruebas | `.\mvnw.cmd clean verify` | `sh ./mvnw clean verify` |
| Ejecutar el JAR | `java -jar target/spring-reactive-0.1.0.jar` | `java -jar target/spring-reactive-0.1.0.jar` |

Las pruebas de `verify` levantan un servidor en un puerto disponible y usan H2 en memoria por defecto. La [guía de pruebas](docs/pruebas.md#karate-con-postgresql-real) muestra cómo repetir los contratos sobre PostgreSQL.

### 3. Docker Desktop

El [Dockerfile](Dockerfile) compila el JAR en una etapa JDK y ejecuta el servicio con Java 21 como usuario sin privilegios. En Windows, el contenedor llega al PostgreSQL publicado en el host por medio de `host.docker.internal`.

```powershell
docker build -t spring-reactive:local .
docker run --rm --name spring-reactive -p 127.0.0.1:8080:8080 `
  -e POSTGRES_HOST=host.docker.internal -e POSTGRES_DB=spring_reactive `
  -e POSTGRES_USER -e POSTGRES_PASSWORD spring-reactive:local
```

En Linux con Docker Engine, agrega `--add-host=host.docker.internal:host-gateway` si usas el mismo destino. Si ambos contenedores pertenecen a una misma red de Docker, usa el nombre del contenedor de PostgreSQL como `POSTGRES_HOST`.

## Ruta de aprendizaje

| Paso | Ejercicio | Código |
| --- | --- | --- |
| Fuentes | Compara `just`, `empty`, `error`, `never`, `defer`, `generate` y `cache` | [FuentesController](src/main/java/com/doctools/springreactive/reactor/fuentes/FuentesController.java) |
| Orden | Observa el orden de suscripción y emisión de `flatMap`, `flatMapSequential` y `concatMap` | [OrdenController](src/main/java/com/doctools/springreactive/reactor/orden/OrdenController.java) |
| Composición | Empareja con `zip`, intercala con `merge` y detecta la primera señal | [CombinacionesController](src/main/java/com/doctools/springreactive/reactor/combinacion/CombinacionesController.java) |
| Resiliencia | Interpreta vacío, error, tiempo de espera y reintento | [ResilienciaController](src/main/java/com/doctools/springreactive/reactor/resiliencia/ResilienciaController.java) |
| Flujo | Consume SSE, pide lotes y pasa datos con Reactor Context | [FlujosController](src/main/java/com/doctools/springreactive/reactor/flujos/FlujosController.java) |
| Estilo funcional | Usa `RouterFunction` y adapta una operación síncrona | [SaludoFuncional](src/main/java/com/doctools/springreactive/reactor/funcional/SaludoFuncional.java) |
| Orquestación | Llama inventario y precio a la vez y compara tres políticas de error | [OrquestacionService](src/main/java/com/doctools/springreactive/orquestacion/OrquestacionService.java) |
| Persistencia | CRUD con R2DBC y escritura en lote con rollback | [ProductoService](src/main/java/com/doctools/springreactive/persistencia/ProductoService.java) |
| Observabilidad | Registra un tiempo y cuenta recuperaciones por resultado | [ObservabilidadController](src/main/java/com/doctools/springreactive/observabilidad/ObservabilidadController.java) |
| Mensajería | Encola un evento con `Mono.fromFuture` y síguelo desde la API hasta Lambda | [MensajeriaController](src/main/java/com/doctools/springreactive/mensajeria/MensajeriaController.java), [Lambda](terraform/lambda/procesar_eventos.py) |

El código de Reactor se organiza en `reactor.fuentes`, `reactor.orden`, `reactor.combinacion`, `reactor.resiliencia`, `reactor.flujos` y `reactor.funcional`. Los paquetes `orquestacion`, `persistencia`, `observabilidad` y `mensajeria` separan los ejercicios con infraestructura.

## Problemas frecuentes

| Síntoma | Comprobación |
| --- | --- |
| Falla la creación de la conexión | Comprueba contenedor y puerto con `docker ps`, existencia de la base y credenciales |
| El puerto 8080 está en uso | Define `$env:SERVER_PORT = '8081'` y ajusta el puerto de los comandos HTTP o JMeter |
| Un producto devuelve 409 | Consulta `GET /api/productos` y elige otro nombre o repite el ejercicio de transacciones |
| Actuator indica `DOWN` | Revisa la conexión R2DBC y el log de arranque |
| Las métricas faltan en AWS | Revisa el [ejercicio de CloudWatch](docs/cloudwatch.md#publicar-en-aws), la región y el intervalo de publicación |

Referencias oficiales de [Spring Boot 4.0](https://docs.spring.io/spring-boot/4.0/system-requirements.html), [Spring WebFlux](https://docs.spring.io/spring-framework/reference/web/webflux.html), [Reactor](https://projectreactor.io/docs/core/release/reference/) y [Spring Data R2DBC](https://docs.spring.io/spring-data/relational/reference/r2dbc.html).

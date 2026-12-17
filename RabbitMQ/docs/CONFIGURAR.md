# Instalación, arranque y pruebas

[Volver al banco de conocimiento](../README.md)

## Requisitos

| Componente | Versión o puerto |
| --- | --- |
| Java | JDK 25 LTS. Comprueba con `java -version` |
| Maven | Wrapper 3.3.4 que descarga Maven 3.10.3. Comprueba con `.\mvnw.cmd -v` |
| Spring Boot | 4.2.1. El BOM fija Spring AMQP, cliente AMQP, Jackson, PostgreSQL y JUnit |
| Java Stream Client | 1.13.2 fijado en el POM |
| RabbitMQ | 4.x con management, AMQP 5672, Stream 5552, dashboard 15672, métricas 15692 |
| Docker Compose | Plugin v2.23.1 o posterior para `configs.content` |
| PostgreSQL | Solo para `outbox`. La instancia local usa el puerto 5432 |
| PowerShell | 7.2 o posterior para los scripts y ejemplos. Desde Bash puedes usar `./mvnw` con las mismas variables de entorno |

## 1. Broker RabbitMQ local

Desde la raíz, comprueba primero si el contenedor existente ya está operativo.

```powershell
docker ps --filter name=^rabbitmq$
docker exec rabbitmq rabbitmq-diagnostics -q ping
docker exec rabbitmq rabbitmq-diagnostics -q server_version
docker exec rabbitmq rabbitmq-plugins list -e -m
```

Si necesitas levantarlo con el Compose de la raíz, define las credenciales del administrador inicial. Puedes copiar [.env.example](../.env.example) a `.env` para Compose y rellenar el valor localmente. Desde PowerShell también puedes exportarlo a la sesión.

```powershell
$env:RABBITMQ_ADMIN_USERNAME = 'admin'
$env:RABBITMQ_ADMIN_PASSWORD = Read-Host 'Contraseña del administrador local' -MaskInput
docker compose config --quiet
docker compose up -d --wait rabbitmq
docker compose ps
```

Con un volumen previamente inicializado, RabbitMQ conserva sus usuarios y contraseñas existentes. Cambiar `RABBITMQ_ADMIN_PASSWORD` en Compose solo afecta a la inicialización de un volumen nuevo. Usa las credenciales vigentes para la interfaz Management. El archivo publica 5672, 5552, 15672 y los demás puertos declarados en `127.0.0.1`. La configuración `stream.advertised_host = localhost` se diseñó para clientes Java ejecutados desde el host.

Configura el usuario de la aplicación y el vhost aislado. El script se ejecuta en el contenedor mediante `docker exec` y requiere acceso local a Docker.

```powershell
$env:RABBITMQ_VHOST = 'lab'
$env:RABBITMQ_USERNAME = 'rabbit-lab'
$env:RABBITMQ_PASSWORD = Read-Host 'Contraseña dedicada al laboratorio' -MaskInput
.\scripts\configurar-rabbitmq.ps1
docker exec rabbitmq rabbitmqctl list_permissions -p lab
```

Repite las exportaciones en cada terminal Java. El archivo `.env` sirve a Compose. Java lee el entorno del proceso.

Si guardaste `RABBITMQ_PASSWORD` en `.env.local` o `.env`, puedes cargarla sin mostrarla en pantalla. Ajusta el nombre de usuario si elegiste otro al configurar RabbitMQ.

```powershell
$env:RABBITMQ_VHOST = 'lab'
$env:RABBITMQ_USERNAME = 'rabbit-lab'
$archivo = if (Test-Path -LiteralPath .env.local) { '.env.local' } else { '.env' }
$linea = Get-Content -LiteralPath $archivo | Where-Object { $_ -like 'RABBITMQ_PASSWORD=*' } | Select-Object -First 1
if (!$linea) { throw "Completa RABBITMQ_PASSWORD en $archivo o expórtala directamente." }
$env:RABBITMQ_PASSWORD = ($linea -split '=', 2)[1]
```

## 2. Compilar y arrancar

```powershell
.\mvnw.cmd clean verify
java -jar target/rabbitmq-lab-1.0.0.jar
```

En otra terminal usa `Invoke-RestMethod 'http://127.0.0.1:8080/api/labs'` para enumerar las prácticas. El [primer mensaje](../README.md#primer-mensaje-en-cinco-minutos) permite comprobar el flujo de publicación y entrega. También puedes usar `.\mvnw.cmd spring-boot:run` durante el desarrollo.

| Variable | Valor habitual | Función |
| --- | --- | --- |
| `RABBITMQ_HOST` y `RABBITMQ_PORT` | `localhost` y `5672` | Conexión AMQP |
| `RABBITMQ_VHOST` | `lab` al usar el script | Aislamiento. YAML usa `/` si omites la variable |
| `RABBITMQ_USERNAME` y `RABBITMQ_PASSWORD` | Usuario de aplicación | Credenciales AMQP y Stream |
| `STREAM_HOST` y `STREAM_PORT` | `localhost` y `5552` | Descubrimiento inicial del protocolo Stream |
| `LAB_STREAMS` | `true` | `false` desactiva ejercicios de cliente nativo. El Stream por AMQP permanece |
| `LAB_CONSUMERS` | `true` | Deshabilita los consumidores con `false` |
| `STREAM_TLS` | `false` | Activa TLS en el cliente Stream si el broker escucha por TLS |
| `LAB_HTTP_PORT` y `LAB_HTTP_ADDRESS` | `8080` y `127.0.0.1` | Puerto y dirección de la API de práctica |
| `LAB_TRACKING_NAME` | `lab-projection-v1` | Identidad persistente del consumidor manual Stream |

## 3. Productor y consumidor en JVM separadas

Arranca cada proceso con las mismas variables RabbitMQ. El perfil `producer` desactiva los listeners. Por defecto, cada JVM abre su propia conexión y el worker recibe de forma asíncrona.

```powershell
# Terminal A. Publicador.
java -jar target/rabbitmq-lab-1.0.0.jar --spring.profiles.active=producer --server.port=8081
# Terminal B. Consumidor.
java -jar target/rabbitmq-lab-1.0.0.jar --server.port=8082
# Terminal C. Genera trabajo y observa al consumidor.
Invoke-RestMethod 'http://127.0.0.1:8081/api/labs/quorum' -Method Post -ContentType 'application/json' -Body '{"text":"preparar pedido distribuido"}'
Invoke-RestMethod 'http://127.0.0.1:8082/api/labs/observations?exercise=quorum'
```

Para comprobar almacenamiento, inicia solo el productor, publica a `classic`, revisa `Ready` en RabbitMQ y luego inicia el worker. Para agregar otro worker, usa un puerto distinto y asigna un `LAB_TRACKING_NAME` diferente a cada proyección Stream independiente. Dos consumidores AMQP de una misma cola compiten por entregas, mientras dos colas enlazadas a un fanout reciben cada una su copia.

## 4. PostgreSQL opcional

Usa el contenedor PostgreSQL local. El script crea exclusivamente `rabbitmq_lab` si falta. El perfil aplica [el esquema](../src/main/resources/db/outbox.sql) al arrancar.

```powershell
docker ps --filter name=postgres-db
.\scripts\configurar-postgres.ps1
$env:LAB_DB_URL = 'jdbc:postgresql://localhost:5432/rabbitmq_lab'
$env:LAB_DB_USERNAME = 'myuser'
$env:LAB_DB_PASSWORD = Read-Host 'Contraseña del PostgreSQL local' -MaskInput
java -jar target/rabbitmq-lab-1.0.0.jar --spring.profiles.active=outbox
```

Combina `--spring.profiles.active=producer,outbox` para el publicador. La planificación del relay se habilita con `outbox` y el consumidor de ese ejercicio respeta el perfil `producer`. El resto del proyecto arranca sin PostgreSQL.

## 5. Pruebas reproducibles

```powershell
.\mvnw.cmd clean verify
.\scripts\probar-integracion.ps1
# Con las variables de PostgreSQL y la base inicializada:
.\scripts\probar-integracion.ps1 -Outbox
```

`verify` compila, ejecuta JUnit y empaqueta el JAR. El script de integración usa un productor en 18081 y un consumidor en 18082, compara observaciones por id, prueba los errores y reinicia el consumidor para comprobar la reanudación del offset. Cierra las JVM que inició y deja los logs en `target/integration-*`. Usa un vhost dedicado sin consumidores ajenos para evitar que otra instancia se lleve los mensajes.

La verificación local pasó con RabbitMQ 4.4.1, Java 25 y PostgreSQL 17. Maven ejecutó 14 pruebas unitarias y la integración con `-Outbox` recorrió los 23 ejercicios. La prueba inspecciona dos canales en una conexión AMQP, verifica el descubrimiento Stream en ambas JVM y comprueba orden por clave y reparto entre particiones en Super Stream. También se comprobó una republicación con una sola fila de proyección y la elección de un nuevo líder quorum con dos de tres réplicas.

Revisa [diagnóstico y políticas](OPERACION.md) ante rechazos, timeouts, problemas de TLS o conflictos de declaración. Detén un JAR interactivo con `Ctrl+C`. Si levantaste el broker por Compose, puedes detenerlo con `docker compose stop rabbitmq`, conservando su volumen.

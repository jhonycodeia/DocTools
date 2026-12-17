# Configuración y compilación

## Requisitos

| Herramienta | Uso |
| --- | --- |
| JDK 25 | Compilar y arrancar los servicios. Comprueba con `java -version`. |
| Maven Wrapper | Maven 3.10.3 fijado en `.mvn/wrapper/maven-wrapper.properties`. Descarga Maven y las dependencias en el primer uso. |
| cURL o Postman | Ejecutar las recetas. Ver [peticiones y transportes](peticiones.md). |
| Node.js 24 y npm | Generar Postman, componer el supergrafo y verificar peticiones en vivo. |
| PostgreSQL local | Ejercicios de JDBC, Flyway, persistencia y concurrencia. |
| Apollo Router Core 2.19.2 | Ejecutar operaciones que atraviesan los dos subgrafos. |
| Docker Compose | Alternativa para levantar PostgreSQL o el router. |

Ejecuta los comandos desde `graphql-ejercicios`.

## Compilar y arrancar

```powershell
.\mvnw.cmd -B -ntp clean verify
java -jar servicios/catalogo/target/catalogo-1.0.0-SNAPSHOT.jar
```

En Bash usa `sh ./mvnw -B -ntp clean verify`. También puedes abrir el `pom.xml` raíz como proyecto Maven en tu IDE y ejecutar `AplicacionCatalogo` y `AplicacionResenas`.

Para ejecutar Reseñas, abre otra terminal:

```powershell
java -jar servicios/resenas/target/resenas-1.0.0-SNAPSHOT.jar
```

El perfil predeterminado carga datos en memoria. Reiniciar Catálogo restablece las semillas. Reseñas usa un conjunto independiente de datos didácticos. Los JAR se pueden ejecutar por separado.

| Comprobación | URL |
| --- | --- |
| GraphiQL Catálogo | [localhost:8091/graphiql](http://127.0.0.1:8091/graphiql) |
| SDL Catálogo | [localhost:8091/graphql/schema](http://127.0.0.1:8091/graphql/schema) |
| Estado Catálogo | [localhost:8091/actuator/health](http://127.0.0.1:8091/actuator/health) |
| GraphiQL Reseñas | [localhost:8092/graphiql](http://127.0.0.1:8092/graphiql) |

## PostgreSQL local

Usa el usuario `myuser`, contraseña `mypassword` y una base nueva llamada `graphql_ejercicios`. Si el rol ya existe con acceso a esa base, continúa con el arranque. Para preparar una instalación local, conecta como administrador de PostgreSQL, por ejemplo `psql -U postgres -d postgres`. Ejecuta las instrucciones que correspondan a objetos aún inexistentes:

```sql
CREATE ROLE myuser LOGIN PASSWORD 'mypassword';
CREATE DATABASE graphql_ejercicios OWNER myuser;
```

Si prefieres un contenedor local en un puerto 5432 libre:

```powershell
docker compose --profile postgres up -d postgres
```

Arranca Catálogo con el perfil. Flyway crea las tablas, restricciones, índice y semillas. La misma migración se ejecuta una vez por base de datos.

```powershell
java -jar servicios/catalogo/target/catalogo-1.0.0-SNAPSHOT.jar --spring.profiles.active=postgres
```

| Variable de entorno | Valor local predeterminado | Uso |
| --- | --- | --- |
| `GQL_DB_URL` | `jdbc:postgresql://127.0.0.1:5432/graphql_ejercicios` | URL JDBC del catálogo. |
| `GQL_DB_USER` | `myuser` | Rol de PostgreSQL. |
| `GQL_DB_PASSWORD` | `mypassword` | Clave del rol. |
| `GQL_ADMIN_USUARIO` | `admin` | Usuario Basic Auth para mutaciones. |
| `GQL_ADMIN_CLAVE` | `admin-local` | Clave local para mutaciones. |
| `RESENAS_GRAPHQL_URL` | `http://127.0.0.1:8092/graphql` | Destino del cliente GraphQL saliente del catálogo. |
| `SERVER_ADDRESS` | `127.0.0.1` | Interfaz de escucha de cada aplicación. |
| `SERVER_PORT` | `8091` / `8092` | Puerto de cada aplicación según el proceso. |

Ejemplo para PostgreSQL en 55433 o para un usuario distinto:

```powershell
$env:GQL_DB_URL = 'jdbc:postgresql://127.0.0.1:55433/graphql_ejercicios'
$env:GQL_DB_USER = 'myuser'
$env:GQL_DB_PASSWORD = 'mypassword'
java -jar servicios/catalogo/target/catalogo-1.0.0-SNAPSHOT.jar --spring.profiles.active=postgres
```

Si Flyway indica que el esquema contiene tablas ajenas, usa una base nueva dedicada a los ejercicios. El contrato espera que el usuario pueda crear objetos en el esquema de la base elegida. Los datos sobreviven al reinicio de Catálogo.

## Probar

```powershell
# Unidades del catálogo y contratos de los dos servicios.
.\mvnw.cmd -B -ntp verify

# Añade la prueba JDBC con PostgreSQL local ya arrancado.
$env:GQL_PROBAR_POSTGRES = '1'
.\mvnw.cmd -B -ntp verify
Remove-Item Env:GQL_PROBAR_POSTGRES

# Ejecuta las recetas contra ambos servicios arrancados.
node herramientas/verificar-http.mjs

# Incluye la verificación del router. Usa --postgres si Catálogo usa ese perfil.
node herramientas/verificar-http.mjs --router --postgres
```

La verificación HTTP escribe `target/evidencia-http.md`. Crea un libro de ejercicio con ISBN nuevo y realiza dos ediciones. Emplea una base de práctica porque el libro queda guardado si usas PostgreSQL. Los clientes pueden probar de nuevo las recetas en cualquier orden, con la excepción del parche que exige la versión actual y de la segunda página que usa el cursor recibido.

Las pruebas que requieren PostgreSQL se activan con `GQL_PROBAR_POSTGRES=1`. La prueba JDBC limpia su fila de prueba y deja las semillas. Los informes JUnit XML quedan en `servicios/*/target/surefire-reports`.

## Diagnóstico rápido

| Síntoma | Qué comprobar |
| --- | --- |
| Error de versión al compilar | `java -version` y el Java que imprime `.\mvnw.cmd -v`. |
| No conecta a PostgreSQL | Puerto y credenciales bajo `GQL_DB_*`, base creada y perfil `postgres`. |
| HTTP 401 | Credenciales Basic enviadas y usuario del proceso. |
| HTTP 200 con `errors` | JSON de respuesta, en especial `errors[].path` y `extensions.codigo`. |
| HTTP 405/422 con escritura | Enviar mutaciones por POST. |
| WebSocket cierra al conectar | Ruta de Catálogo y subprotocolo `graphql-transport-ws`. |
| Router devuelve error de subgrafo | Arranque de ambos JAR y las URL de destino configuradas. |

Referencias de producto y configuración. [Spring Boot 4.2](https://docs.spring.io/spring-boot/4.2/reference/web/spring-graphql.html) · [Propiedades de Spring Boot](https://docs.spring.io/spring-boot/4.2/appendix/application-properties/index.html) · [Maven Wrapper](https://maven.apache.org/tools/wrapper/) · [Flyway y PostgreSQL](https://documentation.red-gate.com/flyway/reference/database-driver-reference/postgresql-database).

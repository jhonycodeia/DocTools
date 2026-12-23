# Pruebas y carga

[Volver al README](../README.md) · [Peticiones REST](api.md) · [Implementación](implementacion.md)

## Ejecutar con Maven

```powershell
.\mvnw.cmd clean verify
```

Maven ejecuta JUnit y Karate, compila el código y empaqueta el JAR. H2 usa R2DBC y un esquema equivalente en memoria. Las pruebas HTTP levantan Spring Boot en un puerto aleatorio e invocan Netty, incluidos los dos servicios del ejercicio de orquestación.

| Grupo | Cobertura | Archivo o reporte |
| --- | --- | --- |
| JUnit y StepVerifier | Fuentes, vacío, error, tiempo virtual, orden, combinaciones, retry, demanda, SSE, contexto y ruta funcional | [OperadoresTest](../src/test/java/com/doctools/springreactive/reactor/OperadoresTest.java) |
| Mockito y StepVerifier | Suscripción concurrente, cancelación, error diferido, recuperación parcial, CRUD y métricas | [OrquestacionTest](../src/test/java/com/doctools/springreactive/orquestacion/OrquestacionTest.java), [PersistenciaObservabilidadTest](../src/test/java/com/doctools/springreactive/PersistenciaObservabilidadTest.java) |
| Karate y JUnit | Contratos HTTP, cabeceras, JSON, SSE, Actuator, estados, confirmación y rollback del lote | [Features](../src/test/resources/karate/) y `target/karate-reports/karate-summary.html` |
| Surefire | Resultados de las clases JUnit, incluida la ejecución que agrupa Karate | `target/surefire-reports/` |
| JMeter | Respuesta y latencia bajo usuarios concurrentes, incluidas lecturas R2DBC y recuperación | [Plan JMX](../jmeter/reactivo.jmx) y `target/jmeter/<ejecución>/reporte/index.html` |
| Mensajería | Confirmación y errores del SDK simulado, contrato HTTP 202/400 y respuesta parcial de Lambda | [PublicadorSqsTest](../src/test/java/com/doctools/springreactive/mensajeria/PublicadorSqsTest.java) y [pruebas Python](../terraform/lambda/test_procesar_eventos.py) |

```powershell
.\mvnw.cmd '-Dtest=OperadoresTest,OrquestacionTest,PersistenciaObservabilidadTest' test
.\mvnw.cmd '-Dtest=ApiKarateTest' test
```

`StepVerifier` es la API de Reactor para verificar señales. Define el publicador dentro del proveedor de `withVirtualTime` para que Reactor instale su reloj virtual antes de que se creen los temporizadores. En las pruebas con Mockito, `TestPublisher` permite comprobar cuántos publicadores ya están suscritos y `PublisherProbe` confirma la cancelación de la rama pendiente.

## Karate con PostgreSQL real

Usa la base `spring_reactive` preparada en [configuración](../README.md#1-postgresql-local). Los escenarios crean nombres únicos y borran los productos creados por los caminos exitosos. Un fallo antes de la limpieza puede dejar filas con prefijo `karate-` en esta base de laboratorio.

```powershell
$env:LAB_TEST_R2DBC_URL = 'r2dbc:postgresql://localhost:5432/spring_reactive'
$env:POSTGRES_USER = 'myuser'
$env:POSTGRES_PASSWORD = 'mypassword'
.\mvnw.cmd '-Dtest=ApiKarateTest' test
Remove-Item Env:LAB_TEST_R2DBC_URL
```

Además de verificar el estado HTTP 409, el escenario de rollback consulta el listado y comprueba que las filas insertadas antes del duplicado se revirtieron. El escenario de lote válido verifica el orden de escritura, el estado 201 y la disponibilidad de los IDs.

El reporte de esta corrida se guarda en `target/karate-postgres-reports/karate-summary.html`.

## JMeter 5.6.3

1. Arranca el servicio con [Maven o Docker](../README.md#configuración-y-ejecución).
2. Ejecuta el plan con el script en PowerShell o abre el JMX en la GUI para inspeccionarlo.
3. Abre el HTML desde la ruta que muestra el script.

```powershell
.\jmeter\ejecutar.ps1 -Puerto 8080 -Usuarios 10 -Rampa 3 -Ciclos 5
.\jmeter\ejecutar.ps1 -Ejecutable 'C:/apache-jmeter-5.6.3/bin/jmeter.bat' -Usuarios 2 -Ciclos 1
```

En Bash puedes invocar JMeter directamente. Elige una ruta de salida nueva para cada corrida.

```bash
mkdir -p target/jmeter
salida="$(mktemp -d target/jmeter/corrida-XXXXXX)"
jmeter -n -t jmeter/reactivo.jmx -l "$salida/resultados.jtl" -j "$salida/jmeter.log" \
  -e -o "$salida/reporte" -Jhost=127.0.0.1 -Jpuerto=8080 -Jusuarios=10 -Jrampa=3 -Jciclos=5
```

Cada usuario ejecuta siete solicitudes por ciclo, todas de lectura. El escenario estricto con fallo inducido espera 503 y la aserción lo cuenta como correcto. El script revisa tanto el número de muestras como sus aserciones y devuelve error si alguna falla. Compara los percentiles p95 y p99, el rendimiento por segundo y el porcentaje de errores al cambiar los usuarios.

Referencias de [StepVerifier](https://projectreactor.io/docs/core/release/reference/testing.html), [Karate con Java](https://docs.karatelabs.io/getting-started/install-dependencies/) y [JMeter en modo CLI](https://jmeter.apache.org/usermanual/get-started.html#non_gui).

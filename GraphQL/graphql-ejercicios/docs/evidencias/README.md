# Evidencias de ejecución

- [Respuestas HTTP, SSE, WebSocket y Apollo Router](http.md)
- [Error parcial observado al detener Reseñas](error-parcial.md)
- [APQ directo y rechazo de un documento que no coincide con el hash](apq-directo.md)
- [Resultado inicial y parche de `@defer`](defer.md)
- [Cómo repetir la compilación y las pruebas](../configuracion.md#probar)

Las capturas contienen cuerpos enviados, estados HTTP y respuestas de los servidores ejecutados contra PostgreSQL local. Los identificadores de alta y correlación se generan al ejecutar los ejemplos. Puedes reproducir una captura en `target/evidencia-http.md` sin editar la documentación publicada.

La ejecución con Apollo Router verificó 45 interacciones. La ejecución directa contra los subgrafos verificó 44, entre ellas APQ con el marcador de GraphQL Java. Una prueba adicional detuvo Reseñas y comprobó `data.libro.titulo`, el campo remoto nulo y el código `DEPENDENCIA_NO_DISPONIBLE`.

Las pruebas unitarias verifican alta, ISBN duplicado, distinción entre nulo y omitido, autores desconocidos y control de versión. Las pruebas de contrato arrancan Spring y ejecutan los resolvers con `GraphQlTester`. La prueba JDBC activa Flyway y valida las escrituras concurrentes contra un servidor PostgreSQL real. La prueba de entrega incremental activa `@defer` directamente en GraphQL Java.

## Maven y PostgreSQL

Ejecución del 17 de diciembre de 2026 con Java 25, Spring Boot 4.2.1 y PostgreSQL 18.6 local en un puerto de prueba. Flyway aplicó `V1__biblioteca.sql` a una base nueva en la primera ejecución. La siguiente compilación limpia validó la base en versión 1.

| Clase | Pruebas | Fallos | Errores |
| --- | ---: | ---: | ---: |
| `EditarCatalogoTest` | 4 | 0 | 0 |
| `AplicacionCatalogoTest` | 7 | 0 | 0 |
| `CatalogoPostgresTest` | 1 | 0 | 0 |
| `EntregaIncrementalTest` | 1 | 0 | 0 |
| `AplicacionResenasTest` | 2 | 0 | 0 |
| **Total** | **15** | **0** | **0** |

```text
Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## Comandos reproducibles

```powershell
$env:GQL_PROBAR_POSTGRES = '1'
.\mvnw.cmd -B -ntp verify
Remove-Item Env:GQL_PROBAR_POSTGRES

# Con ambos JAR y Apollo Router levantados
node herramientas/verificar-http.mjs --router --postgres

# Con Catálogo levantado y Reseñas detenido
node herramientas/verificar-http.mjs --dependencia-caida --postgres
```

Consulta los reportes XML de Maven en `servicios/*/target/surefire-reports`. La prueba JDBC usa una base dedicada y elimina la fila que crea. La verificación HTTP conserva el libro creado en la base de práctica.

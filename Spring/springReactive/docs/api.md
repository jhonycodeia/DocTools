# Peticiones REST

[Volver al README](../README.md) · [Implementación](implementacion.md) · [Pruebas](pruebas.md)

Los comandos usan PowerShell y `curl.exe`. En Linux o macOS puedes usar `curl` con las mismas opciones y sustituir `$base` por la URL. Para ejecutar los ejemplos de escritura de esta guía se usa `Invoke-RestMethod` de PowerShell.

```powershell
$base = 'http://localhost:8080'
```

## Señales, orden y combinaciones

| Método y ruta | Parámetros o valores | Resultado esperado |
| --- | --- | --- |
| GET `/api/fuentes/mono/{fuente}` | `just`, `just-or-empty`, `defer`, `supplier` | 200 y un valor de texto |
| GET `/api/fuentes/mono/{fuente}` | `empty`, `error`, `never` | 200 vacío, 422 con problema o 200 con texto alternativo tras 150 ms |
| GET `/api/fuentes/flux/{fuente}` | `just`, `iterable`, `range`, `generate` | 200 y un arreglo de enteros |
| GET `/api/fuentes/suscripciones` | — | 200 y valores evaluados en varias suscripciones |
| GET `/api/orden/{operador}` | `flat-map`, `flat-map-sequential`, `concat-map` | 200 y orden observado de las tres tareas |
| GET `/api/combinaciones/zip` | `vacio=true` opcional | 200 y `{"nombre":"cuaderno","numero":42}`, o cuerpo vacío |
| GET `/api/combinaciones/zip-flux` | — | 200 y pares hasta agotar la fuente más corta |
| GET `/api/combinaciones/{operador}` | `merge`, `concat`, `race` | 200 y valores por orden de llegada, suscripción o primera señal |
| GET `/api/resiliencia/fallback` | `caso=ok`, `vacio`, `error`, `timeout` | 200 y valor principal o alternativa |
| GET `/api/resiliencia/retry` | `fallos=0..3` | 200 tras hasta tres intentos, 503 si se agotan y 400 fuera del rango |

```powershell
foreach ($fuente in 'just','just-or-empty','defer','supplier','empty','error','never') {
    curl.exe -si "$base/api/fuentes/mono/$fuente"
}
foreach ($fuente in 'just','iterable','range','generate') {
    curl.exe -s "$base/api/fuentes/flux/$fuente"
}
curl.exe -s "$base/api/fuentes/suscripciones"
foreach ($op in 'flat-map','flat-map-sequential','concat-map') {
    curl.exe -s "$base/api/orden/$op"
}
curl.exe -s "$base/api/combinaciones/zip"
curl.exe -si "$base/api/combinaciones/zip?vacio=true"
curl.exe -s "$base/api/combinaciones/zip-flux"
foreach ($op in 'merge','concat','race') {
    curl.exe -s "$base/api/combinaciones/$op"
}
foreach ($caso in 'ok','vacio','error','timeout') {
    curl.exe -s "$base/api/resiliencia/fallback?caso=$caso"
}
curl.exe -si "$base/api/resiliencia/retry?fallos=2"
curl.exe -si "$base/api/resiliencia/retry?fallos=3"
```

## SSE, contexto y ruta funcional

| Método y ruta | Entrada | Respuesta |
| --- | --- | --- |
| GET `/api/flujos/sse` | `Accept: text/event-stream` | Cinco eventos `dato` con IDs de 0 a 4 |
| GET `/api/flujos/lotes` | — | `[[20,40],[60,80],[100]]` |
| GET `/api/flujos/contexto` | Cabecera `X-Lab-Id`, por defecto `local` | `{"id":"peticion-1"}` para la cabecera de ejemplo |
| GET `/api/funcional/saludo` | `nombre`, por defecto `Reactor` | `{"mensaje":"Hola, Ada"}` para el nombre de ejemplo |

```powershell
curl.exe -N -H "Accept: text/event-stream" "$base/api/flujos/sse"
curl.exe -s "$base/api/flujos/lotes"
curl.exe -s -H "X-Lab-Id: peticion-1" "$base/api/flujos/contexto"
curl.exe -s "$base/api/funcional/saludo?nombre=Ada"
```

## Dependencias HTTP y orquestación

| Método y ruta | Entrada | Respuesta |
| --- | --- | --- |
| GET `/api/dependencias/inventario` | `falla=true` opcional | 200 con valor 12 o 503 |
| GET `/api/dependencias/precio` | `falla=true` opcional | 200 con valor 42 o 503 |
| GET `/api/orquestacion/estricto` | `fallaInventario`, `fallaPrecio` | 200 `completo` o 503 `no_disponible` al primer fallo |
| GET `/api/orquestacion/parcial` | Los mismos booleanos | 200 `completo` o `parcial` con un resultado por dependencia |
| GET `/api/orquestacion/esperar` | Los mismos booleanos | 200 `completo` o 503 `no_disponible` tras terminar ambas llamadas |

```powershell
curl.exe -si "$base/api/dependencias/inventario"
curl.exe -si "$base/api/dependencias/precio?falla=true"
curl.exe -si "$base/api/orquestacion/estricto"
curl.exe -si "$base/api/orquestacion/estricto?fallaInventario=true"
curl.exe -si "$base/api/orquestacion/parcial?fallaPrecio=true"
curl.exe -si "$base/api/orquestacion/esperar?fallaInventario=true&fallaPrecio=true"
```

Ejemplo de respuesta parcial cuando falla el precio:

```json
{
  "estado": "parcial",
  "resultados": [
    {"servicio": "inventario", "ok": true, "valor": 12, "error": null},
    {"servicio": "precio", "ok": false, "valor": null, "error": "Falló la dependencia precio"}
  ]
}
```

## Productos con PostgreSQL

| Método y ruta | Cuerpo | Respuestas |
| --- | --- | --- |
| GET `/api/productos` | — | 200 y arreglo ordenado por ID |
| GET `/api/productos/{id}` | — | 200 o 404 |
| POST `/api/productos` | `{"nombre":"Cuaderno","precio":12.75}` | 201 con `Location`, 400 o 409 |
| PUT `/api/productos/{id}` | Mismo formato del POST | 200, 400, 404 o 409 |
| DELETE `/api/productos/{id}` | — | 204 o 404 |
| POST `/api/productos/lote` | `{"productos":[{"nombre":"A","precio":1.25}]}` | 201, 400 o 409 con rollback |

El nombre admite hasta 80 caracteres y se guarda sin espacios al principio o al final. El precio admite hasta diez enteros y dos decimales, con mínimo 0.01. El lote acepta de uno a veinte productos.

```powershell
$nombre = "Cuaderno-$(Get-Random)"
$cuerpo = @{ nombre = $nombre; precio = 12.75 } | ConvertTo-Json
$producto = Invoke-RestMethod -Method Post "$base/api/productos" -ContentType 'application/json' -Body $cuerpo
$id = $producto.id
curl.exe -s "$base/api/productos/$id"
curl.exe -s "$base/api/productos"
$cuerpo = @{ nombre = $nombre; precio = 14.50 } | ConvertTo-Json
Invoke-RestMethod -Method Put "$base/api/productos/$id" -ContentType 'application/json' -Body $cuerpo
curl.exe -si -X DELETE "$base/api/productos/$id"
curl.exe -si "$base/api/productos/$id"
```

Para comprobar el rollback, envía en un lote dos nombres iguales. El estado esperado es 409. Busca el identificador por nombre después del intento y verifica que no apareció en la lista.

```powershell
$duplicado = "Rollback-$(Get-Random)"
$lote = @{ productos = @(@{ nombre = $duplicado; precio = 1.25 },
                         @{ nombre = $duplicado; precio = 2.50 }) } | ConvertTo-Json -Depth 4
Invoke-RestMethod -Method Post "$base/api/productos/lote" -ContentType 'application/json' -Body $lote
Invoke-RestMethod "$base/api/productos" | Where-Object nombre -eq $duplicado
```

## Observabilidad

| Método y ruta | Parámetros | Respuesta |
| --- | --- | --- |
| GET `/api/observabilidad/operacion` | `fallback=true` opcional | `{"resultado":"ok"}` o `{"resultado":"fallback"}` |
| GET `/actuator/health` | — | Estado del proceso y de sus componentes |
| GET `/actuator/metrics` | — | Nombres de métricas registradas |
| GET `/actuator/metrics/{nombre}` | `tag=resultado:fallback` cuando aplique | Mediciones de la serie filtrada |

```powershell
curl.exe -s "$base/api/observabilidad/operacion"
curl.exe -s "$base/api/observabilidad/operacion?fallback=true"
curl.exe -s "$base/actuator/health"
curl.exe -s "$base/actuator/metrics"
curl.exe -s "$base/actuator/metrics/lab.operacion.resultados?tag=resultado:fallback"
```

[Ejercicios de métricas, panel y alarma](cloudwatch.md)

## Mensajería

Con el perfil `sqs` y una URL de cola configurada:

| Método y ruta | Cuerpo | Respuestas |
| --- | --- | --- |
| POST `/api/mensajeria/eventos` | `{"tipo":"PRODUCTO_CREADO","referencia":"p-21"}` | 202 con `eventoId` y `mensajeId`, 400 por datos inválidos o 503 si SQS falla |

```powershell
$cuerpo = @{ tipo = 'PRODUCTO_CREADO'; referencia = 'p-21' } | ConvertTo-Json
Invoke-RestMethod -Method Post "$base/api/mensajeria/eventos" -ContentType 'application/json' -Body $cuerpo
```

[Resultados en Lambda y ejercicio de cola de fallidos](mensajeria.md)

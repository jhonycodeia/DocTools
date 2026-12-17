# Stream nativo, retention y replay

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/stream/ReplayExercise.java) · [Configuración común](../CONFIGURAR.md)

Publicar en un log y volver a leer por offset o instante.

## Configuración

`lab.stream.replay`. Puerto 5552. Retención de 7 días y 128 MB con segmentos de 16 MB. Worker en vivo desde `next`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/stream-replay" -Method Post -ContentType 'application/json' -Body '{"text":"evento de inventario retenido"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=stream-replay") |
    Where-Object messageId -eq $envio.id
```

Obtén el offset del registro. Publica `{"text":"leer","option":"offset","number":0}` cambiando 0 por el offset observado. La respuesta devuelve el id original y `reproducido`. `first` inicia desde el primer segmento retenido, `last` desde el último chunk, `next` espera publicaciones futuras, y `timestamp` usa epoch ms con granularidad de chunk. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
environment.streamCreator().stream(STREAM).maxAge(Duration.ofDays(7))
        .maxLengthBytes(ByteCapacity.MB(128)).maxSegmentSizeBytes(ByteCapacity.MB(16)).create();
```

El archivo enlazado arriba contiene los imports y el contexto completo. La retención elimina segmentos y puede dejar el segmento activo. Calcula la ventana de replay según volumen real. En el ejemplo la solicitud espera hasta cinco segundos, devuelve el primer mensaje disponible y cierra la suscripción. Implementa paginación o un proceso de backfill para lecturas masivas.


[Referencia oficial](https://www.rabbitmq.com/docs/streams)

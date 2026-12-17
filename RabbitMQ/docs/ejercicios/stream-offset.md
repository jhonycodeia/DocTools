# Checkpoint manual y reanudación

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/stream/OffsetTrackingExercise.java) · [Configuración común](../CONFIGURAR.md)

Reanudar después de reiniciar un consumidor con identidad estable.

## Configuración

`lab.stream.offset`. Identidad `LAB_TRACKING_NAME`, por defecto `lab-projection-v1`. `first` se usa cuando todavía falta un checkpoint.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/stream-offset" -Method Post -ContentType 'application/json' -Body '{"text":"aplicar proyección con checkpoint"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=stream-offset") |
    Where-Object messageId -eq $envio.id
```

Espera que el journal marque `checkpoint solicitado` y deja unos segundos para persistencia. Detén el consumidor, envía otro mensaje desde el productor y reinicia el worker con el mismo nombre. Se lee lo pendiente después del checkpoint persistido. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
environment.consumerBuilder().stream(STREAM).name(trackingName)
        .offset(OffsetSpecification.first()).manualTrackingStrategy().builder()
        .messageHandler((context, message) -> {
            aplicarEfecto(message);
            context.storeOffset();
        }).build();
```

El archivo enlazado arriba contiene los imports y el contexto completo. Guarda offsets tras completar el efecto. El checkpoint es asíncrono y una caída puede repetir trabajo. Dos instancias simultáneas con el mismo nombre pueden mezclar checkpoints si carecen de coordinación. Usa nombres distintos para proyecciones independientes. Si efecto y cursor deben ser atómicos, usa la misma transacción en tu almacén externo.


[Referencia oficial](https://rabbitmq.github.io/rabbitmq-stream-java-client/stable/htmlsingle/#tracking-the-offset-for-a-consumer)

# Super stream, partitions y orden por clave

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/stream/SuperStreamExercise.java) · [Configuración común](../CONFIGURAR.md)

Particionar eventos por cliente y distribuir el grupo consumidor.

## Configuración

`lab.stream.super` con tres streams subyacentes. El publicador calcula hash de `key`. El grupo `lab-super-group-v1` usa single active y auto tracking.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/super-stream" -Method Post -ContentType 'application/json' -Body '{"text":"cliente A evento 1","key":"cliente-a"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=super-stream") |
    Where-Object messageId -eq $envio.id
```

Publica otro evento del mismo cliente. Ambos aparecerán en la misma `lab.stream.super-N` con offsets de esa partición. Prueba varias claves y observa distribución y suscriptores. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

### Comprobar particiones y orden

```powershell
$api = 'http://127.0.0.1:8080'
$ids = foreach ($key in @('cliente-a', 'cliente-a') + @(1..12 | ForEach-Object { "cliente-$_" })) {
    $body = @{ text = "Evento para $key"; key = $key } | ConvertTo-Json -Compress
    (Invoke-RestMethod "$api/api/labs/super-stream" -Method Post -ContentType 'application/json' -Body $body).id
}
(Invoke-RestMethod "$api/api/labs/observations?exercise=super-stream") |
    Where-Object { $_.messageId -in $ids } | Select-Object source, messageId, detail
docker exec rabbitmq rabbitmqctl list_bindings -p lab source_name destination_name routing_key |
    Select-String 'lab[.]stream[.]super'
```

Comprueba que los dos primeros mensajes tienen la misma `source` y el segundo tiene un offset mayor. Entre clientes diferentes aparecerán varias particiones. Los offsets de distintas particiones se comparan por separado. `probar-integracion.ps1` automatiza ambas verificaciones. Usa la guía de [Conexiones Stream](stream-connections.md) para observar el cliente que publica y consume.

## Fragmento para copiar

```java
environment.streamCreator().stream(SUPER).superStream().partitions(3).creator().create();
environment.producerBuilder().superStream(SUPER)
        .routing(message -> message.getApplicationProperties().get("key").toString())
        .producerBuilder().build();
```

El archivo enlazado arriba contiene los imports y el contexto completo. El super stream es una topología lógica. Cada partición tiene su líder, réplicas y offsets. Cambiar número de particiones puede alterar el mapeo por hash. Diseña migración, orden de transición y monitoreo por partición. Escala consumidores hasta el paralelismo que permite el grupo.


[Referencia oficial](https://www.rabbitmq.com/docs/streams#super-streams)

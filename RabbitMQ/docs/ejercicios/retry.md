# Retry queue con TTL y presupuesto

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/reliability/RetryQueueExercise.java) · [Configuración común](../CONFIGURAR.md)

Dar tiempo a un fallo transitorio y apartar los fallos agotados.

## Configuración

`lab.retry.work` → publish confirmado a `lab.retry.wait` → TTL 1000 ms → DLX de vuelta a work. Fallo definitivo → `lab.retry.dlx` → `lab.retry.dead`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/retry" -Method Post -ContentType 'application/json' -Body '{"text":"operación temporalmente indisponible","option":"transient"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=retry") |
    Where-Object messageId -eq $envio.id
```

En intento 0 se programa otro envío. En 1 aparece `recuperado`. Con `option=permanent` verás intentos 0, 1 y 2, luego DLQ y `x-death`. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
var retry = MessageBuilder.fromClonedMessage(message)
        .setHeader("lab-attempt", attempt + 1).build();
amqp.send("", RETRY, retry);
channel.basicAck(tag, false);
```

El archivo enlazado arriba contiene los imports y el contexto completo. Haz el ACK después del confirm y conserva el mismo identificador. Un fallo entre ambos puede duplicar publicaciones. Usa idempotencia, presupuestos separados por nivel de retraso y guarda errores al agotar el presupuesto. El DLX clásico del ejemplo es best effort. Para reintentos locales cortos puedes usar un interceptor con backoff; recuerda que ocupa la ejecución del consumidor.


[Referencia oficial](https://www.rabbitmq.com/docs/dlx)

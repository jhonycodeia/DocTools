# Alternate exchange para mensajes sin ruta

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/exchange/AlternateExercise.java) · [Configuración común](../CONFIGURAR.md)

Conservar publicaciones que el exchange principal no pudo enrutar.

## Configuración

`lab.alternate.exchange` direct con fallback `lab.alternate.fallback` fanout. Clave `known` hacia `lab.alternate.known`. Fallback hacia `lab.alternate.unrouted`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/alternate" -Method Post -ContentType 'application/json' -Body '{"text":"inspeccionar routing inesperado","key":"unknown"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=alternate") |
    Where-Object messageId -eq $envio.id
```

El publish se confirma y el mensaje aparece en `lab.alternate.unrouted`. Publica con `key=known` para llegar al destino principal. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
DirectExchange primary = ExchangeBuilder.directExchange(EXCHANGE)
        .alternate(FALLBACK_EXCHANGE).build();
```

El archivo enlazado arriba contiene los imports y el contexto completo. Usa una política `alternate-exchange` si necesitas cambiar el destino en operación. El alternate exchange trata mensajes al publicar. El DLX trata mensajes que ya entraron en una cola y luego fueron rechazados, expiraron o superaron límites.


[Referencia oficial](https://www.rabbitmq.com/docs/ae)

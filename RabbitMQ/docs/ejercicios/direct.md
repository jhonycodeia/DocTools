# Direct exchange, confirms y returns

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/exchange/DirectExercise.java) · [Configuración común](../CONFIGURAR.md)

Entregar un mensaje a la cola cuya binding key coincide de forma exacta.

## Configuración

`lab.direct.exchange`. Bindings `billing → lab.direct.billing` y `shipping → lab.direct.shipping`. Confirms correlacionados y `mandatory`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/direct" -Method Post -ContentType 'application/json' -Body '{"text":"crear despacho","key":"shipping"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=direct") |
    Where-Object messageId -eq $envio.id
```

Recibe solo `lab.direct.shipping`. Cambia `key` a `sin-destino` y verifica HTTP 422. El broker puede confirmar el publish aunque devuelva el mensaje como `NO_ROUTE`. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
BindingBuilder.bind(shipping).to(exchange).with("shipping");
amqp.publish(EXCHANGE, "shipping", payload);
```

El archivo enlazado arriba contiene los imports y el contexto completo. Usa [AmqpSupport](../../src/main/java/dev/rabbithq/lab/rabbit/AmqpSupport.java) para correlacionar `CorrelationData` y consultar `getReturned()` después del confirm. El ACK de publicación describe al broker. Comprueba el procesamiento con observaciones, eventos o trazas.


[Referencia oficial](https://www.rabbitmq.com/docs/publishers)

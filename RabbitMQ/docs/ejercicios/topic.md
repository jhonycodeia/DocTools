# Topic exchange y patrones

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/exchange/TopicExercise.java) · [Configuración común](../CONFIGURAR.md)

Distribuir eventos según su tipo, región o estado en segmentos separados por puntos.

## Configuración

`lab.topic.exchange`. `order.*.created` enlaza `lab.topic.created` y `order.#` enlaza `lab.topic.orders`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/topic" -Method Post -ContentType 'application/json' -Body '{"text":"pedido creado","key":"order.co.created"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=topic") |
    Where-Object messageId -eq $envio.id
```

Reciben ambas colas. Repite con `order.cancelled` y recibe solo `lab.topic.orders`. `*` consume un segmento y `#` permite cero o más. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
BindingBuilder.bind(created).to(exchange).with("order.*.created");
BindingBuilder.bind(orders).to(exchange).with("order.#");
```

El archivo enlazado arriba contiene los imports y el contexto completo. Diseña una convención en segmentos. Evita convenios ambiguos entre publicadores. Cada flujo de negocio puede usar una cola enlazada con su propio patrón y escalar consumidores dentro de esa cola.


[Referencia oficial](https://www.rabbitmq.com/docs/exchanges)

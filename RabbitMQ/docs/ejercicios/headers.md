# Headers exchange, x-match y tipos

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/exchange/HeadersExercise.java) · [Configuración común](../CONFIGURAR.md)

Seleccionar destinos evaluando varios atributos del mensaje.

## Configuración

`lab.headers.exchange`. `lab.headers.all` exige `region=co` y `format=json`. `lab.headers.any` exige cualquiera. La routing key va vacía.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/headers" -Method Post -ContentType 'application/json' -Body '{"text":"pedido colombiano","key":"co","option":"json"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=headers") |
    Where-Object messageId -eq $envio.id
```

Reciben ambas colas. Con `key=co` y `option=pdf` recibe solo `lab.headers.any`. Con `region=mx` y `format=pdf` se obtiene 422. `key` se traduce a `region` y `option` a `format`. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
var filter = Map.<String, Object>of("region", "co", "format", "json");
BindingBuilder.bind(all).to(exchange).whereAll(filter).match();
BindingBuilder.bind(any).to(exchange).whereAny(filter).match();
```

El archivo enlazado arriba contiene los imports y el contexto completo. El tipo AMQP del valor importa al comparar encabezados. Define tipos y nombres estables y mantén filtros cortos para que los bindings sean fáciles de auditar.


[Referencia oficial](https://www.rabbitmq.com/docs/exchanges)

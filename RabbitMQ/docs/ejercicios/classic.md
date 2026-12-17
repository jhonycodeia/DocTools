# Cola classic y exchange por defecto

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/queue/ClassicExercise.java) · [Configuración común](../CONFIGURAR.md)

Recibir tareas en una cola durable.

## Configuración

`lab.classic`. Tipo classic explícito. Publicación a `""` con routing key `lab.classic`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/classic" -Method Post -ContentType 'application/json' -Body '{"text":"reservar inventario"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=classic") |
    Where-Object messageId -eq $envio.id
```

Verás una entrega desde `lab.classic`. Arranca solo productor para que se acumulen mensajes en `Ready` y después arranca el consumidor. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
QueueBuilder.durable("lab.classic").classic().build();
```

El archivo enlazado arriba contiene los imports y el contexto completo. Declara una cola durable, publica mensajes persistentes con confirm y deja el ACK al retorno exitoso. Cada worker en la misma cola compite por las entregas. Revisa capacidad, backlog y tamaño de payload.


[Referencia oficial](https://www.rabbitmq.com/docs/queues)

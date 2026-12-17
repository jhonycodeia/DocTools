# TTL de cola y TTL por mensaje

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/reliability/TtlExercise.java) · [Configuración común](../CONFIGURAR.md)

Expirar trabajo cuya ventana de validez termina.

## Configuración

`lab.ttl.wait` tiene `x-message-ttl=5000` y carece de consumidores. El exchange por defecto enruta expirados a `lab.ttl.expired`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/ttl" -Method Post -ContentType 'application/json' -Body '{"text":"cotización válida por 750 ms","number":750}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=ttl") |
    Where-Object messageId -eq $envio.id
```

Aparece en `lab.ttl.expired` con `reason=expired`. Con `number=10000` rige el menor TTL permitido por la cola y la publicación. La expiración observable depende también de la posición del mensaje. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
QueueBuilder.durable(WAIT).classic().ttl(5000)
        .deadLetterExchange("").deadLetterRoutingKey(DEAD).build();
```

El archivo enlazado arriba contiene los imports y el contexto completo. `expiration` es texto con milisegundos. `x-message-ttl` limita edad del mensaje y `x-expires` define caducidad de una cola sin uso. Una cola de retry con TTL homogéneo evita esperas inesperadas por mensajes anteriores de TTL largo.


[Referencia oficial](https://www.rabbitmq.com/docs/ttl)

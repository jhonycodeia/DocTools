# Cola quorum y Raft

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/queue/QuorumExercise.java) · [Configuración común](../CONFIGURAR.md)

Replicar una cola de trabajo y conservar su disponibilidad ante la caída de una minoría.

## Configuración

`lab.quorum`, durable, tipo `quorum`. Exchange por defecto.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/quorum" -Method Post -ContentType 'application/json' -Body '{"text":"confirmar pago"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=quorum") |
    Where-Object messageId -eq $envio.id
```

Verás una entrega desde `lab.quorum`. Para observar tres miembros, followers y failover sigue el [ejercicio de clúster](cluster.md). Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
QueueBuilder.durable("lab.quorum").quorum().build();
```

El archivo enlazado arriba contiene los imports y el contexto completo. Declara la cola cuando todos los miembros del clúster estén listos y observa su composición. La mayoría con tres miembros es dos. Para mensajes que excedan el límite de entregas configura DLX y política acorde al negocio.


[Referencia oficial](https://www.rabbitmq.com/docs/quorum-queues)

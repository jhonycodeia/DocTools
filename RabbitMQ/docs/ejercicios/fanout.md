# Fanout y suscriptores independientes

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/exchange/FanoutExercise.java) · [Configuración común](../CONFIGURAR.md)

Emitir una copia a auditoría y a notificaciones.

## Configuración

`lab.fanout.exchange` con colas `lab.fanout.audit` y `lab.fanout.notifications`. El binding no utiliza la routing key.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/fanout" -Method Post -ContentType 'application/json' -Body '{"text":"publicar aviso a todos"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=fanout") |
    Where-Object messageId -eq $envio.id
```

Dos observaciones con el mismo `message_id` y distintas colas. Una pausa en un consumidor permite que se acumule su copia mientras el otro procesa. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
BindingBuilder.bind(audit).to(exchange);
BindingBuilder.bind(notifications).to(exchange);
```

El archivo enlazado arriba contiene los imports y el contexto completo. Crea una cola durable por servicio y enlázala antes de publicar. Cada servicio aplica su propio ACK y políticas de error. Puedes agregar varios workers a la cola de un servicio.


[Referencia oficial](https://www.rabbitmq.com/docs/exchanges)

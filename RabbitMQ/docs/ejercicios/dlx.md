# Dead Letter Exchange y Dead Letter Queue

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/reliability/DeadLetterExercise.java) · [Configuración común](../CONFIGURAR.md)

Apartar un fallo permanente y conservar su información.

## Configuración

`lab.dlx.input` con DLX `lab.dlx.exchange` y dead letter key `rejected`. Exchange enlazado a `lab.dlx.dead`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/dlx" -Method Post -ContentType 'application/json' -Body '{"text":"instrucción que debe rechazarse"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=dlx") |
    Where-Object messageId -eq $envio.id
```

Primero se registra el fallo terminal. Después se registra la acción en `lab.dlx.dead` con `x-death`, `reason=rejected` y la cola de origen. El listener de inspección consume la DLQ del ejercicio. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
QueueBuilder.durable(INPUT).classic()
        .deadLetterExchange(EXCHANGE).deadLetterRoutingKey("rejected").build();
```

El archivo enlazado arriba contiene los imports y el contexto completo. En operación conserva la DLQ disponible para triage y define alertas y autorización para redrive. Usa políticas para cambios de configuración. Para garantías mayores estudia la estrategia `at-least-once` de quorum, el destino y `overflow=reject-publish`.


[Referencia oficial](https://www.rabbitmq.com/docs/dlx)

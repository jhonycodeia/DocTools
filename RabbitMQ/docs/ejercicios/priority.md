# Prioridad en cola classic

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/queue/PriorityExercise.java) · [Configuración común](../CONFIGURAR.md)

Procesar primero determinadas tareas que siguen listas en la cola.

## Configuración

`lab.priority` con `x-max-priority=5`. Asigna `priority` a cada mensaje.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/priority" -Method Post -ContentType 'application/json' -Body '{"text":"atención urgente","number":5}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=priority") |
    Where-Object messageId -eq $envio.id
```

El detalle contiene `prioridad=5`. Para observar orden publica con consumidor detenido y compara tareas de prioridad 0 y 5 al iniciarlo. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
QueueBuilder.durable("lab.priority").classic().maxPriority(5).build();
```

El archivo enlazado arriba contiene los imports y el contexto completo. Mantén pocos niveles de prioridad y prefetch moderado. El broker prioriza lo que sigue listo. Considera colas separadas si requieres cuotas por nivel o si la carga urgente puede postergar indefinidamente otros trabajos.


[Referencia oficial](https://www.rabbitmq.com/docs/priority)

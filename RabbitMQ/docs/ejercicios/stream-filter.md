# Filtrado Stream y postFilter

[Índice](../../README.md) · [Código del ejercicio](../../src/main/java/dev/rabbithq/lab/stream/FilteringExercise.java) · [Configuración común](../CONFIGURAR.md)

Leer solo una categoría y reducir el tráfico entre broker y consumidor.

## Configuración

`lab.stream.filter`. El productor escribe `key` como application property. El consumidor se suscribe a `co` y verifica `postFilter`.

Arranca la aplicación contra el vhost local. La clase del ejercicio declara esta topología al iniciar o abrir la conexión.

## Probar

```powershell
$api = 'http://127.0.0.1:8080'
$envio = Invoke-RestMethod "$api/api/labs/stream-filter" -Method Post -ContentType 'application/json' -Body '{"text":"evento para Colombia","key":"co"}'
$envio
(Invoke-RestMethod "$api/api/labs/observations?exercise=stream-filter") |
    Where-Object messageId -eq $envio.id
```

Con `key=co` aparece una observación. Con `key=mx` la publicación se confirma y el consumidor de `co` la omite. Si la consulta inicial llega antes que el consumidor, vuelve a consultar. Para dos JVM usa el puerto del productor en el `POST` y el del consumidor en el `GET`.

## Fragmento para copiar

```java
environment.consumerBuilder().stream(STREAM)
        .filter().values("co")
        .postFilter(msg -> "co".equals(msg.getApplicationProperties().get("key")))
        .builder();
```

El archivo enlazado arriba contiene los imports y el contexto completo. Usa categorías con cardinalidad moderada. El filtro del servidor emplea un Bloom filter y puede enviar falsos positivos. El postFilter valida el verdadero valor de la propiedad.


[Referencia oficial](https://rabbitmq.github.io/rabbitmq-stream-java-client/stable/htmlsingle/#filtering)

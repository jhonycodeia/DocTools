# Clúster de tres nodos, quorum y failover

[Índice](../../README.md) · [Compose de clúster](../../docker-compose.cluster.yml) · [Código de cola quorum](../../src/main/java/dev/rabbithq/lab/queue/QuorumExercise.java)

El Compose de clúster es independiente del RabbitMQ local. Cada nodo tiene volumen propio y comparte una cookie Erlang. El broker inicial permite incorporar a los otros miembros mediante descubrimiento estático. Se habilita Management en cada nodo con puertos de host separados.

| Nodo | AMQP local | Management |
| --- | --- | --- |
| `rabbit@lab-a` | `5673` | `15673` |
| `rabbit@lab-b` | `5674` | `15676` |
| `rabbit@lab-c` | `5675` | `15677` |

## 1. Arrancar los tres miembros

```powershell
$env:LAB_CLUSTER_USER = 'quorum-lab'
$env:LAB_CLUSTER_PASSWORD = Read-Host 'Contraseña del clúster de práctica' -MaskInput
$env:LAB_CLUSTER_COOKIE = [guid]::NewGuid().ToString('N')
docker compose -f docker-compose.cluster.yml up -d --wait
docker compose -f docker-compose.cluster.yml exec -T lab-a rabbitmqctl cluster_status
```

Mantén los mismos valores de cookie y contraseña al reutilizar los volúmenes. Confirma en `cluster_status` que los tres aparecen en `Running Nodes` antes de crear colas. En un entorno productivo escoge dominios de fallo distintos. Tres contenedores en una máquina comparten disco, anfitrión y alimentación.

Si existe el archivo local `.env.cluster.local` de la verificación, carga sus tres variables en PowerShell para reutilizar esos volúmenes. El archivo está excluido por `.gitignore`.

```powershell
Get-Content -LiteralPath .env.cluster.local | ForEach-Object {
    $nombre, $valor = $_ -split '=', 2
    if ($nombre -in @('LAB_CLUSTER_USER', 'LAB_CLUSTER_PASSWORD', 'LAB_CLUSTER_COOKIE')) {
        Set-Item -Path "Env:$nombre" -Value $valor
    }
}
docker compose -f docker-compose.cluster.yml up -d --wait
```

## 2. Declarar la cola quorum y encontrar sus miembros

En la misma terminal exporta las variables y ejecuta el JAR. El ejercicio de protocolo Stream nativo está deshabilitado en este clúster AMQP.

```powershell
$env:RABBITMQ_VHOST = '/'
$env:RABBITMQ_USERNAME = $env:LAB_CLUSTER_USER
$env:RABBITMQ_PASSWORD = $env:LAB_CLUSTER_PASSWORD
$env:SPRING_RABBITMQ_ADDRESSES = 'localhost:5673,localhost:5674,localhost:5675'
$env:LAB_STREAMS = 'false'
java -jar target/rabbitmq-lab-1.0.0.jar --server.port=8083
```

Desde otra terminal PowerShell con las variables de Compose disponibles:

```powershell
$api = 'http://127.0.0.1:8083'
Invoke-RestMethod "$api/api/labs/quorum" -Method Post -ContentType 'application/json' -Body '{"text":"antes de caída"}'
docker compose -f docker-compose.cluster.yml exec -T lab-a rabbitmq-queues quorum_status --vhost / lab.quorum
Invoke-RestMethod "$api/api/labs/observations?exercise=quorum"
```

La cola debe tener tres miembros, un líder y dos seguidores. El líder ordena las operaciones. Los followers replican el log y una mayoría confirma decisiones. Dos miembros de tres permiten mantener disponibilidad. Cada cola quorum elige su propio líder.

## 3. Detener el líder de esa cola y observar la elección

Usa el nombre de servicio del líder obtenido en el paso anterior. El ejemplo asume `lab-a`. Ajusta `$healthy` para consultar uno de los nodos que se queda activo.

```powershell
$leader = 'lab-a'
$healthy = 'lab-b'
docker compose -f docker-compose.cluster.yml stop $leader
docker compose -f docker-compose.cluster.yml exec -T $healthy rabbitmq-queues quorum_status --vhost / lab.quorum
Invoke-RestMethod "$api/api/labs/quorum" -Method Post -ContentType 'application/json' -Body '{"text":"después de la elección"}'
Invoke-RestMethod "$api/api/labs/observations?exercise=quorum"
docker compose -f docker-compose.cluster.yml start $leader
docker compose -f docker-compose.cluster.yml exec -T $healthy rabbitmqctl cluster_status
```

Durante la elección puede haber un timeout o fallo transitorio. Espera a que `quorum_status` muestre un líder, y vuelve a intentar la prueba. Para comprobar pérdida de mayoría en el clúster de práctica, detén dos miembros, observa la indisponibilidad de esa cola y recupera al menos uno antes de seguir. Si repites con `lab.classic`, el nodo que la aloja determina su disponibilidad aunque el clúster siga activo. Consulta [Quorum queues](https://www.rabbitmq.com/docs/quorum-queues) y [clustering](https://www.rabbitmq.com/docs/clustering).

Cierra el JAR con `Ctrl+C` y ejecuta `docker compose -f docker-compose.cluster.yml stop` para conservar los tres volúmenes. Los nombres, puertos y volúmenes del RabbitMQ principal quedan independientes.

# Ejecuta los ejercicios contra RabbitMQ real con dos JVM y PostgreSQL opcional.
[CmdletBinding()]
param([int]$ProducerPort = 18081, [int]$ConsumerPort = 18082, [switch]$Outbox)

$ErrorActionPreference = "Stop"
if (!$env:RABBITMQ_USERNAME -or !$env:RABBITMQ_PASSWORD) { throw "Configura las credenciales de RabbitMQ." }
if ($ProducerPort -eq $ConsumerPort) { throw "Usa puertos distintos." }
if ($Outbox -and (!$env:LAB_DB_USERNAME -or !$env:LAB_DB_PASSWORD)) {
    throw "Configura las credenciales de PostgreSQL para -Outbox."
}
$root = Split-Path -Parent $PSScriptRoot
$jar = Join-Path $root "target/rabbitmq-lab-1.0.0.jar"
if (!(Test-Path -LiteralPath $jar)) { throw "Compila primero con .\mvnw.cmd clean verify." }
$runId = [guid]::NewGuid().ToString("N")
$logDir = Join-Path $root "target/integration-$runId"
New-Item -ItemType Directory -Path $logDir | Out-Null
$publisher = "http://127.0.0.1:$ProducerPort"
$workerUrl = "http://127.0.0.1:$ConsumerPort"
$tracking = "it-$runId"
$workerProfile = if ($Outbox) { "outbox" } else { "default" }
$producerProfile = if ($Outbox) { "producer,outbox" } else { "producer" }
$processes = [System.Collections.Generic.List[System.Diagnostics.Process]]::new()

function Start-Lab([string]$name, [int]$port, [string]$profiles) {
    $arguments = @("-jar", ('"{0}"' -f $jar), "--server.port=$port", "--spring.profiles.active=$profiles",
        "--lab.streams.enabled=true", "--LAB_TRACKING_NAME=$tracking")
    $stdout = Join-Path $logDir "$name.log"
    $stderr = Join-Path $logDir "$name.err.log"
    $process = Start-Process -FilePath "java" -WindowStyle Hidden -PassThru -WorkingDirectory $root -ArgumentList $arguments -RedirectStandardOutput $stdout -RedirectStandardError $stderr
    $processes.Add($process)
    return $process
}

function Wait-Until([scriptblock]$condition, [string]$description, [int]$seconds = 25) {
    $limit = (Get-Date).AddSeconds($seconds)
    do {
        if (& $condition) { return }
        Start-Sleep -Milliseconds 300
    } while ((Get-Date) -lt $limit)
    throw "Tiempo agotado: $description. Revisa $logDir."
}

function Wait-Ready([string]$baseUrl, [string]$name) {
    Wait-Until {
        try { (Invoke-RestMethod "$baseUrl/actuator/health/readiness" -TimeoutSec 3).status -eq 'UP' }
        catch { $false }
    } "arranque $name" 50
}

function Publish([string]$exercise, [hashtable]$command) {
    if (!$command.ContainsKey("text")) { $command.text = "$exercise-$runId" }
    $body = $command | ConvertTo-Json -Compress
    Invoke-RestMethod "$publisher/api/labs/$exercise" -Method Post -ContentType "application/json" -Body $body -TimeoutSec 15
}

function Read-Observations([string]$exercise) {
    Invoke-RestMethod "$workerUrl/api/labs/observations?exercise=$exercise" -TimeoutSec 3
}

function Observe([string]$exercise, [string]$id, [string]$source, [string]$detail = "") {
    Wait-Until {
        $entries = Read-Observations $exercise
        @($entries | Where-Object {
            $_.messageId -eq $id -and $_.source -like $source -and $_.detail -like "*$detail*"
        }).Count -gt 0
    } "$exercise $source $detail"
    Write-Host "OK $exercise $source $detail"
}

try {
    $worker = Start-Lab "worker" $ConsumerPort $workerProfile
    $null = Start-Lab "producer" $ProducerPort $producerProfile
    Wait-Ready $workerUrl "worker"
    Wait-Ready $publisher "producer"

    foreach ($exercise in @("classic", "quorum", "channel", "priority", "single-active")) {
        $sent = Publish $exercise @{}
        Observe $exercise $sent.id "lab.$exercise"
    }
    $sent = Publish "channel" @{text = "rechazar"}
    Observe "channel" $sent.id "lab.channel" "nack sin requeue"
    $sent = Publish "amqp-connections" @{}
    if ($sent.detail -notmatch 'topología=(\d+) \(cerrado\), publicación=(\d+), heartbeat=\d+s; conexión cerrada' -or $Matches[1] -eq $Matches[2]) {
        throw "Se esperaban dos canales distintos en una conexión AMQP."
    }
    Observe "amqp-connections" $sent.id "lab.amqp.connections" "lab-amqp-connections-"
    $sent = Publish "direct" @{key = "shipping"}
    Observe "direct" $sent.id "lab.direct.shipping"
    $unroutable = Invoke-WebRequest "$publisher/api/labs/direct" -Method Post -ContentType "application/json" -Body '{"text":"sin ruta","key":"unknown"}' -SkipHttpErrorCheck -TimeoutSec 15
    if ($unroutable.StatusCode -ne 422) { throw "Se esperaba 422 para la publicación sin ruta." }
    Write-Host "OK mandatory return"
    foreach ($case in @(
        @{id="topic"; sources=@("lab.topic.created","lab.topic.orders")},
        @{id="fanout"; sources=@("lab.fanout.audit","lab.fanout.notifications")},
        @{id="headers"; sources=@("lab.headers.all","lab.headers.any")},
        @{id="alternate"; sources=@("lab.alternate.unrouted")},
        @{id="order-event"; sources=@("lab.events.fulfillment","lab.events.analytics")}
    )) {
        $sent = Publish $case.id @{}
        foreach ($source in $case.sources) { Observe $case.id $sent.id $source }
    }
    $headers = Publish "headers" @{option = "pdf"}
    Observe "headers" $headers.id "lab.headers.any"
    $sent = Publish "dlx" @{}
    Observe "dlx" $sent.id "lab.dlx.dead" "rejected"
    $sent = Publish "retry" @{}
    Observe "retry" $sent.id "lab.retry.work" "recuperado"
    $sent = Publish "retry" @{option = "permanent"}
    Observe "retry" $sent.id "lab.retry.dead" "expired"
    $sent = Publish "ttl" @{}
    Observe "ttl" $sent.id "lab.ttl.expired" "expired"

    $sent = Publish "stream-amqp" @{}
    Observe "stream-amqp" $sent.id "lab.stream.amqp" "offset="
    $sent = Publish "stream-connections" @{}
    Observe "stream-connections" $sent.id "lab.stream.connections" "protocolo=stream ambiente=lab-stream-connections-"
    foreach ($processLog in @("producer.log", "worker.log")) {
        if (!(Select-String -LiteralPath (Join-Path $logDir $processLog) -Pattern 'stream-connections ambiente=.* destino=' -Quiet)) {
            throw "Falta evidencia del descubrimiento Stream en $processLog."
        }
    }
    $sent = Publish "stream-replay" @{}
    Observe "stream-replay" $sent.id "lab.stream.replay" "en vivo"
    $entries = Read-Observations "stream-replay"
    $detail = ($entries | Where-Object messageId -eq $sent.id).detail
    $offset = [long]([regex]::Match($detail, 'offset=(\d+)').Groups[1].Value)
    $replay = Publish "stream-replay" @{option = "offset"; number = $offset}
    if ($replay.id -ne $sent.id -or $replay.status -ne "reproducido") { throw "El replay devolvió otro evento." }
    Write-Host "OK replay por offset"
    $sent = Publish "super-stream" @{key = "cliente-a"}
    Observe "super-stream" $sent.id "lab.stream.super-*" "cliente=cliente-a"
    $second = Publish "super-stream" @{key = "cliente-a"}
    Observe "super-stream" $second.id "lab.stream.super-*" "cliente=cliente-a"
    $entries = Read-Observations "super-stream"
    $firstDelivery = $entries | Where-Object messageId -eq $sent.id
    $secondDelivery = $entries | Where-Object messageId -eq $second.id
    $firstOffset = [long]([regex]::Match($firstDelivery.detail, 'offset=(\d+)').Groups[1].Value)
    $secondOffset = [long]([regex]::Match($secondDelivery.detail, 'offset=(\d+)').Groups[1].Value)
    if ($firstDelivery.source -ne $secondDelivery.source -or $firstOffset -ge $secondOffset) {
        throw "La misma clave debe conservar partición y avanzar el offset."
    }
    $keys = foreach ($index in 1..12) { (Publish "super-stream" @{key = "cliente-$index"}).id }
    Wait-Until {
        $entries = Read-Observations "super-stream"
        $observed = @($entries | Where-Object { $_.messageId -in $keys })
        $partitions = @($observed.source | Sort-Object -Unique)
        $observed.Count -eq $keys.Count -and $partitions.Count -gt 1
    } "distribución entre particiones del super stream"
    Write-Host "OK super stream conserva orden por clave y distribuye claves distintas"
    $rejected = Publish "stream-filter" @{key = "mx"}
    $sent = Publish "stream-filter" @{key = "co"}
    Observe "stream-filter" $sent.id "lab.stream.filter"
    $group = "it-$runId"
    $unique = Publish "stream-dedup" @{key = $group; number = 1}
    $duplicate = Publish "stream-dedup" @{key = $group; number = 1}
    $barrier = Publish "stream-dedup" @{key = $group; number = 2}
    Observe "stream-dedup" $unique.id "lab.stream.dedup"
    Observe "stream-dedup" $barrier.id "lab.stream.dedup"
    $entries = Invoke-RestMethod "$workerUrl/api/labs/observations"
    if ($entries.messageId -contains $duplicate.id -or $entries.messageId -contains $rejected.id) {
        throw "Se observó un mensaje que debía quedar fuera del filtro o la deduplicación."
    }
    Write-Host "OK filtro y deduplicacion"
    if ($Outbox) {
        $sent = Publish "outbox" @{}
        Observe "outbox" $sent.id "lab.outbox.events" "persistida"
    }

    $processed = Publish "stream-offset" @{}
    Observe "stream-offset" $processed.id "lab.stream.offset" "checkpoint"
    Start-Sleep -Seconds 6
    Stop-Process -Id $worker.Id
    $worker.WaitForExit()
    $pending = Publish "stream-offset" @{}
    $null = Start-Lab "worker-restarted" $ConsumerPort $workerProfile
    Wait-Ready $workerUrl "worker-restarted"
    Observe "stream-offset" $pending.id "lab.stream.offset" "checkpoint"
    $entries = Read-Observations "stream-offset"
    if ($entries.messageId -contains $processed.id) { throw "El consumidor volvió a leer el checkpoint anterior." }
    Write-Host "OK reanudacion de offset tras reinicio"
    Write-Host "Integración completada. Logs: $logDir"
} finally {
    foreach ($process in $processes) {
        if (!$process.HasExited) { Stop-Process -Id $process.Id }
    }
}

# Crea el vhost del laboratorio y un usuario sin permisos administrativos.
[CmdletBinding()]
param([string]$Container = "rabbitmq")

$ErrorActionPreference = "Stop"
if (!$env:RABBITMQ_USERNAME -or !$env:RABBITMQ_PASSWORD) {
    throw "Configura RABBITMQ_USERNAME y RABBITMQ_PASSWORD antes de ejecutar este script."
}
if ($env:RABBITMQ_USERNAME -in @("admin", "guest")) {
    throw "Usa un usuario dedicado al laboratorio."
}

function Invoke-Broker {
    docker exec $Container rabbitmqctl @args
    if ($LASTEXITCODE -ne 0) { throw "Falló rabbitmqctl. Revisa el mensaje de RabbitMQ." }
}

$vhost = if ($env:RABBITMQ_VHOST) { $env:RABBITMQ_VHOST } else { "lab" }
if ($vhost -eq "/") { throw "Usa un vhost dedicado al laboratorio." }

Invoke-Broker add_vhost $vhost
$userList = (Invoke-Broker -q list_users) -split [Environment]::NewLine
$userPattern = '^' + [regex]::Escape($env:RABBITMQ_USERNAME) + '\s'
if (!($userList -match $userPattern)) {
    Invoke-Broker add_user $env:RABBITMQ_USERNAME $env:RABBITMQ_PASSWORD
}

# exchange por defecto se representa como amq.default en el control de acceso.
Invoke-Broker set_permissions -p $vhost $env:RABBITMQ_USERNAME '^lab[.].*$' '^(lab[.].*|amq[.]default)$' '^(lab[.].*|amq[.]default)$'
Write-Host "Vhost $vhost configurado. Si el usuario ya existía, usa su contraseña vigente."

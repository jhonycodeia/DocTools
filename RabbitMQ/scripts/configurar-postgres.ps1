# Crea una base exclusivamente para el ejercicio de outbox.
[CmdletBinding()]
param([string]$Container = "postgres-db", [string]$Owner = "myuser")

$ErrorActionPreference = "Stop"
if ($Owner -notmatch '^[a-z_][a-z_0-9]*$') {
    throw "Owner debe ser un identificador PostgreSQL en minúsculas."
}
$exists = docker exec $Container psql -U $Owner -d postgres -v ON_ERROR_STOP=1 -Atc "SELECT 1 FROM pg_database WHERE datname = 'rabbitmq_lab'"
if ($LASTEXITCODE -ne 0) { throw "No se pudo consultar PostgreSQL." }
if ($exists -ne "1") {
    docker exec $Container createdb -U $Owner "--owner=$Owner" rabbitmq_lab
    if ($LASTEXITCODE -ne 0) { throw "No se pudo crear rabbitmq_lab." }
} else {
    Write-Host "La base rabbitmq_lab ya existe."
}

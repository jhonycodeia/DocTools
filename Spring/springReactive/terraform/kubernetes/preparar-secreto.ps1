[CmdletBinding()]
param(
    [string]$Contexto = 'spring-reactive-lab',
    [string]$CuentaAws = ''
)

$ErrorActionPreference = 'Stop'
$infraestructura = Split-Path -Parent $PSScriptRoot
$region = terraform "-chdir=$infraestructura" output -raw region
if ($LASTEXITCODE) { throw 'No se pudo leer la región desde Terraform' }
$arn = terraform "-chdir=$infraestructura" output -raw aurora_secret_arn
if ($LASTEXITCODE) { throw 'No se pudo leer el ARN del secreto desde Terraform' }
$config = terraform "-chdir=$infraestructura" output -json kubernetes | ConvertFrom-Json
if ($LASTEXITCODE -or !$config.cluster) { throw 'Primero crea el clúster EKS' }
$endpoint = terraform "-chdir=$infraestructura" output -raw eks_endpoint
if ($LASTEXITCODE) { throw 'No se pudo leer el endpoint de EKS desde Terraform' }
$servidor = kubectl --context $Contexto config view --minify -o 'jsonpath={.clusters[0].cluster.server}'
if ($LASTEXITCODE -or $servidor -ne $endpoint) {
    throw 'El contexto de kubectl debe apuntar al clúster EKS de este laboratorio'
}

$opciones = @('--region', $region)
if ($CuentaAws) { $opciones += @('--profile', $CuentaAws) }
$valor = aws @opciones secretsmanager get-secret-value --secret-id $arn --query SecretString --output text
if ($LASTEXITCODE) { throw 'AWS no pudo leer el secreto de Aurora' }
$credenciales = $valor | ConvertFrom-Json
if (!$credenciales.username -or !$credenciales.password) { throw 'El secreto no contiene las credenciales esperadas' }

$namespace = @{
    apiVersion = 'v1'
    kind = 'Namespace'
    metadata = @{ name = $config.namespace }
}
$namespace | ConvertTo-Json -Depth 5 -Compress | kubectl --context $Contexto apply --server-side -f -
if ($LASTEXITCODE) { throw 'No se pudo preparar el namespace de Kubernetes' }

$secreto = @{
    apiVersion = 'v1'
    kind = 'Secret'
    type = 'Opaque'
    metadata = @{ name = 'spring-reactive-db'; namespace = $config.namespace }
    data = @{
        POSTGRES_USER = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($credenciales.username))
        POSTGRES_PASSWORD = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($credenciales.password))
    }
}
$secreto | ConvertTo-Json -Depth 5 -Compress | kubectl --context $Contexto apply --server-side -f -
if ($LASTEXITCODE) { throw 'No se pudo aplicar el secreto de Aurora a Kubernetes' }

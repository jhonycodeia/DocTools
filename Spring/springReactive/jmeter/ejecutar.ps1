[CmdletBinding()]
param(
    [string]$Servidor = '127.0.0.1',
    [ValidateSet('http', 'https')][string]$Protocolo = 'http',
    [ValidateRange(1, 65535)][int]$Puerto = 8080,
    [ValidateRange(1, 1000)][int]$Usuarios = 4,
    [ValidateRange(0, 3600)][int]$Rampa = 2,
    [ValidateRange(1, 10000)][int]$Ciclos = 3,
    [string]$Ejecutable = 'jmeter'
)

$ErrorActionPreference = 'Stop'
$plan = Join-Path $PSScriptRoot 'reactivo.jmx'
$directorio = Join-Path (Split-Path -Parent $PSScriptRoot) "target/jmeter/$(Get-Date -Format 'yyyyMMdd-HHmmss-fff')"
New-Item -ItemType Directory -Path $directorio -Force | Out-Null
$resultados = Join-Path $directorio 'resultados.jtl'
$reporte = Join-Path $directorio 'reporte'
$log = Join-Path $directorio 'jmeter.log'

& $Ejecutable -n -t $plan -l $resultados -j $log -e -o $reporte `
    "-Jprotocolo=$Protocolo" "-Jhost=$Servidor" "-Jpuerto=$Puerto" "-Jusuarios=$Usuarios" `
    "-Jrampa=$Rampa" "-Jciclos=$Ciclos" '-Jjmeter.save.saveservice.output_format=csv' `
    '-Jjmeter.save.saveservice.print_field_names=true' '-Jjmeter.save.saveservice.successful=true'
if ($LASTEXITCODE -ne 0) {
    throw "JMeter terminó con código $LASTEXITCODE. Consulta $log"
}

$muestras = @(Import-Csv -LiteralPath $resultados)
$errores = @($muestras | Where-Object { $_.success -ne 'true' })
Write-Output "Reporte HTML en $reporte/index.html"
Write-Output "Muestras: $($muestras.Count). Fallos de aserción: $($errores.Count)."
$esperadas = 7 * $Usuarios * $Ciclos
if ($muestras.Count -ne $esperadas -or $errores.Count -gt 0) {
    throw "Se esperaban $esperadas muestras exitosas. Consulta $resultados"
}

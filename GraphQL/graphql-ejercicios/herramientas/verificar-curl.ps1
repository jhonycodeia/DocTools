param(
    [switch]$Federacion,
    [switch]$DependenciaCaida,
    [string]$Catalogo = 'http://127.0.0.1:8091/graphql',
    [string]$Resenas = 'http://127.0.0.1:8092/graphql',
    [string]$Router = 'http://127.0.0.1:4090/graphql',
    [string]$Informe
)

$ErrorActionPreference = 'Stop'
$proyecto = Split-Path -Parent $PSScriptRoot
if (!$Informe) { $Informe = Join-Path $proyecto 'target/evidencia-curl.md' }
$usuario = $env:GQL_ADMIN_USUARIO ?? 'admin'
$clave = $env:GQL_ADMIN_CLAVE ?? 'admin-local'
$registros = [System.Collections.Generic.List[object]]::new()

function Leer-Peticion([string]$Nombre) {
    Get-Content -LiteralPath (Join-Path $proyecto "peticiones/$Nombre.json") -Raw -Encoding utf8 |
        ConvertFrom-Json -AsHashtable
}

function Confirmar($Condicion, [string]$Descripcion) {
    if (!$Condicion) { throw "No se cumplió la comprobación: $Descripcion" }
}

function Invocar-GraphQl {
    param(
        [string]$Nombre,
        [System.Collections.IDictionary]$Cuerpo,
        [string]$Url = $Catalogo,
        [ValidateSet('POST', 'GET', 'QUERY')][string]$Metodo = 'POST',
        [string]$Accept = 'application/json',
        [int]$Estado = 200,
        [switch]$Admin
    )

    $entrada = [IO.Path]::GetTempFileName()
    $salida = [IO.Path]::GetTempFileName()
    try {
        $opciones = @('--silent', '--show-error', '--max-time', '15', '--no-buffer',
            '--request', $Metodo, '--header', "Accept: $Accept",
            '--write-out', '%{http_code}', '--output', $salida)
        if ($Admin) { $opciones += @('--user', ($usuario + ':' + $clave)) }
        if ($Metodo -eq 'GET') {
            $opciones += '--get'
            foreach ($campo in $Cuerpo.GetEnumerator()) {
                $valor = $campo.Value
                if ($valor -isnot [string]) {
                    $valor = ConvertTo-Json -InputObject $valor -Compress -Depth 20
                }
                $opciones += @('--data-urlencode', "$($campo.Key)=$valor")
            }
        } else {
            $json = ConvertTo-Json -InputObject $Cuerpo -Compress -Depth 20
            [IO.File]::WriteAllText($entrada, $json)
            $opciones += @('--header', 'Content-Type: application/json', '--data-binary', "@$entrada")
        }

        $codigo = & curl.exe @opciones $Url
        if ($LASTEXITCODE -ne 0) { throw "cURL terminó con código $LASTEXITCODE en $Nombre" }
        $contenido = Get-Content -LiteralPath $salida -Raw -Encoding utf8
        $registros.Add([pscustomobject]@{
            Nombre = $Nombre
            Url = $Url
            Metodo = $Metodo
            Accept = $Accept
            Admin = [bool]$Admin
            Cuerpo = $Cuerpo
            Estado = [int]$codigo
            Respuesta = $contenido
        })
        Confirmar ([int]$codigo -eq $Estado) "$Nombre esperaba HTTP $Estado y obtuvo $codigo"
        if ($Accept -eq 'text/event-stream') { return $contenido }
        if (![string]::IsNullOrWhiteSpace($contenido)) {
            return ($contenido | ConvertFrom-Json -AsHashtable)
        }
    } finally {
        Remove-Item -LiteralPath $entrada, $salida -Force
    }
}

function Guardar-Informe {
    $lineas = [System.Collections.Generic.List[string]]::new()
    $cerca = [string][char]96 * 3
    $lineas.AddRange([string[]]@(
        '# Validación con cURL', '', ('Fecha UTC ' + [DateTimeOffset]::UtcNow.ToString('yyyy-MM-dd HH:mm:ss')), '',
        'Cada prueba conserva la petición y la respuesta obtenida. En GET, los campos se envían en la URL.', ''))
    foreach ($registro in $registros) {
        $auth = if ($registro.Admin) { ' · Basic Auth' } else { '' }
        $lineas.AddRange([string[]]@(
            ('## ' + $registro.Nombre), '', ('**' + $registro.Metodo + '** ' + $registro.Url), '',
            ('Accept ' + $registro.Accept + $auth), '', 'Petición', '', ($cerca + 'json'),
            (ConvertTo-Json -InputObject $registro.Cuerpo -Depth 20), $cerca, '',
            ('Respuesta HTTP ' + $registro.Estado), ''))
        if ($registro.Respuesta) {
            $tipo = if ($registro.Accept -eq 'text/event-stream') { 'text' } else { 'json' }
            $lineas.AddRange([string[]]@(($cerca + $tipo), $registro.Respuesta.TrimEnd(), $cerca, ''))
        }
    }
    $ruta = [IO.Path]::GetFullPath($Informe)
    [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($ruta))
    [IO.File]::WriteAllLines($ruta, $lineas)
}

try {
    if ($DependenciaCaida) {
        $resultado = Invocar-GraphQl 'Reseñas fuera de servicio' (Leer-Peticion '23-cliente-remoto')
        Confirmar ($resultado.data.libro.titulo -eq 'GraphQL práctico') 'El dato de Catálogo permanece'
        Confirmar ($null -eq $resultado.data.libro.totalResenasRemotas) 'El campo remoto es nulo'
        Confirmar ($resultado.errors[0].extensions.codigo -eq 'DEPENDENCIA_NO_DISPONIBLE') 'Código de error parcial'
    } else {
        $inicio = Leer-Peticion '01-inicio'
        $resultado = Invocar-GraphQl 'Consulta HTTP GET' $inicio -Metodo GET
        Confirmar ($resultado.data.bienvenido -eq 'Hola, lectora') 'Valor predeterminado en GET'
        $resultado = Invocar-GraphQl 'Consulta HTTP QUERY' $inicio -Metodo QUERY
        Confirmar ($resultado.data.versionApi -eq '1.0') 'QUERY de solo lectura'
        $resultado = Invocar-GraphQl 'Consulta por variable y escalar Fecha' (Leer-Peticion '02-variables')
        Confirmar ($resultado.data.libro.publicado -eq '2025-04-03') 'Fecha del libro semilla'
        $resultado = Invocar-GraphQl 'Alias, fragmentos y directivas' (Leer-Peticion '03-alias-fragmentos')
        Confirmar ($resultado.data.primero.id -eq 'l-01' -and $resultado.data.segundo.id -eq 'l-02' -and
            !$resultado.data.segundo.Contains('isbn')) 'Resolución de fragmentos y condición skip'
        $resultado = Invocar-GraphQl 'Entrada OneOf inválida' (Leer-Peticion '05-oneof-invalido')
        Confirmar ($resultado.errors.Count -gt 0 -and !$resultado.data) 'Validación anterior al resolver'

        $primera = Invocar-GraphQl 'Paginación, primera página' (Leer-Peticion '06-pagina')
        $siguiente = Leer-Peticion '07-siguiente-pagina'
        $siguiente.variables.after = $primera.data.libros.pageInfo.endCursor
        Confirmar ($siguiente.variables.after) 'Cursor de la primera página'
        $resultado = Invocar-GraphQl 'Paginación, uso del cursor' $siguiente
        Confirmar ($resultado.data.libros.nodes[0].id -and
            $resultado.data.libros.nodes[0].id -ne $primera.data.libros.edges[0].node.id) 'Segunda página distinta'
        $resultado = Invocar-GraphQl 'Consulta directa a Reseñas' (Leer-Peticion '24-resenas') -Url $Resenas
        Confirmar ($resultado.data.contarResenas -eq 2) 'Dos reseñas del libro'

        if ($Federacion) {
            $resultado = Invocar-GraphQl 'Federación desde Catálogo' (Leer-Peticion '26-federacion') -Url $Router
            Confirmar ($resultado.data.libro.resenas[0].estrellas -eq 5) 'Reseñas resueltas por el router'
            $resultado = Invocar-GraphQl 'Federación desde Reseñas' (Leer-Peticion '27-federacion-inversa') -Url $Router
            Confirmar ($resultado.data.resena.libro.titulo -eq 'GraphQL práctico') 'Título resuelto por el router'
        }

        $alta = Leer-Peticion '19-alta'
        $alta.variables.entrada.isbn = [string][Random]::Shared.NextInt64(9000000000000L, 9999999999999L)
        $null = Invocar-GraphQl 'Mutación rechazada por QUERY' $alta -Metodo QUERY -Estado 422
        $resultado = Invocar-GraphQl 'Mutación sin autorización' $alta
        Confirmar ($resultado.errors[0].extensions.codigo -in 'SIN_PERMISO', 'SIN_AUTENTICACION') 'Rol ADMIN requerido'
        $resultado = Invocar-GraphQl 'Alta autenticada' $alta -Admin
        $id = $resultado.data.registrarLibro.id
        Confirmar ($id -and $resultado.data.registrarLibro.version -eq 0) 'Persistencia del alta'
        $resultado = Invocar-GraphQl 'ISBN duplicado' $alta -Admin
        Confirmar ($resultado.errors[0].extensions.codigo -eq 'CONFLICTO') 'Unicidad de ISBN'

        $editar = Leer-Peticion '20-edicion-conservar'
        $editar.variables.entrada.id = $id
        $resultado = Invocar-GraphQl 'Parche con sinopsis omitida' $editar -Admin
        Confirmar ($resultado.data.editarLibro.sinopsis -eq $alta.variables.entrada.sinopsis -and
            $resultado.data.editarLibro.version -eq 1) 'El campo omitido conserva su valor'
        $resultado = Invocar-GraphQl 'Parche con versión anterior' $editar -Admin
        Confirmar ($resultado.errors[0].extensions.codigo -eq 'CONFLICTO') 'Control de versión optimista'
        $borrar = Leer-Peticion '21-edicion-borrar'
        $borrar.variables.entrada.id = $id
        $resultado = Invocar-GraphQl 'Parche con sinopsis nula' $borrar -Admin
        Confirmar ($null -eq $resultado.data.editarLibro.sinopsis -and
            $resultado.data.editarLibro.version -eq 2) 'Null explícito borra la sinopsis'

        $pulso = Invocar-GraphQl 'Suscripción SSE' (Leer-Peticion '28-pulso') -Accept 'text/event-stream'
        Confirmar ($pulso -match '"pulso"\s*:\s*1' -and $pulso -match '"pulso"\s*:\s*2' -and
            $pulso -match '"pulso"\s*:\s*3' -and $pulso -match 'event:\s*complete') 'Tres eventos y cierre del flujo SSE'
    }
    Write-Output ("Peticiones cURL verificadas: " + $registros.Count)
} finally {
    Guardar-Informe
}

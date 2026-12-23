# Actuator, Micrometer y CloudWatch

[Volver al README](../README.md) · [Peticiones REST](api.md#observabilidad) · [Pruebas](pruebas.md)

## Ejercicio 1 · Observar la aplicación en local

Arranca el servicio con el perfil por defecto. Genera una respuesta normal y una recuperación, y compara los contadores de Actuator.

```powershell
$base = 'http://localhost:8080'
curl.exe -s "$base/api/observabilidad/operacion"
curl.exe -s "$base/api/observabilidad/operacion?fallback=true"
curl.exe -s "$base/actuator/metrics/lab.operacion.resultados?tag=resultado:ok"
curl.exe -s "$base/actuator/metrics/lab.operacion.resultados?tag=resultado:fallback"
curl.exe -s "$base/actuator/metrics/lab.operacion.duracion"
```

Para comprobar la acción condicional de la orquestación, consulta el contador antes y después de cada petición. El éxito conserva el valor. En modo estricto, un error de dependencia suma una recuperación.

```powershell
curl.exe -s "$base/actuator/metrics/lab.orquestacion.recuperaciones"
curl.exe -s "$base/api/orquestacion/estricto"
curl.exe -s "$base/actuator/metrics/lab.orquestacion.recuperaciones"
curl.exe -s "$base/api/orquestacion/estricto?fallaInventario=true"
curl.exe -s "$base/actuator/metrics/lab.orquestacion.recuperaciones"
```

## Publicar en AWS

El perfil `cloudwatch` crea un `CloudWatchMeterRegistry` con el SDK de AWS y publica las métricas con prefijo `lab.` cada minuto. Las credenciales se resuelven mediante la cadena habitual del SDK Java. Usa una sesión temporal con un perfil local o un rol en el entorno de ejecución. El servicio requiere el permiso `cloudwatch:PutMetricData` para el espacio de nombres elegido. El operador de los ejercicios de consola necesita también los permisos de consulta, creación y eliminación correspondientes.

| Variable | Ejemplo | Efecto |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `cloudwatch` | Habilita el exportador |
| `AWS_PROFILE` | `mi-perfil-lab` | Usa un perfil AWS configurado en el equipo |
| `AWS_REGION` | `us-east-1` | Región de publicación |
| `LAB_CLOUDWATCH_NAMESPACE` | `DocTools/SpringReactive` | Espacio de nombres de las métricas del laboratorio |

```powershell
$env:AWS_PROFILE = 'mi-perfil-lab'
$env:AWS_REGION = 'us-east-1'
$env:LAB_CLOUDWATCH_NAMESPACE = 'DocTools/SpringReactive'
$env:SPRING_PROFILES_ACTIVE = 'cloudwatch'
.\mvnw.cmd spring-boot:run
```

Permiso de ejemplo para la identidad que ejecuta la aplicación:

```json
{
  "Version": "2012-10-17",
  "Statement": [{
    "Effect": "Allow",
    "Action": "cloudwatch:PutMetricData",
    "Resource": "*",
    "Condition": {"StringEquals": {"cloudwatch:namespace": "DocTools/SpringReactive"}}
  }]
}
```

| Medidor de Actuator | Series de CloudWatch | Dimensiones |
| --- | --- | --- |
| `lab.operacion.resultados` | `lab.operacion.resultados.count` | `resultado=ok`, `resultado=fallback` |
| `lab.operacion.duracion` | `lab.operacion.duracion.count`, `.sum`, `.avg`, `.max` | Sin dimensiones propias |
| `lab.orquestacion.recuperaciones` | `lab.orquestacion.recuperaciones.count` | Sin dimensiones propias |

Los contadores exportados representan el incremento dentro del intervalo de publicación. Las dimensiones tienen estados fijos para mantener un conjunto acotado de series. Las etiquetas de una métrica pasan a ser dimensiones de CloudWatch. Los IDs de petición quedan en el ejercicio de Reactor Context.

## Ejercicio 2 · Comparar dos resultados en un panel

Desde otra terminal, indica el mismo perfil, región y namespace usados para arrancar. Genera tráfico de los dos resultados y espera el siguiente intervalo de publicación.

```powershell
$ns = 'DocTools/SpringReactive'
$region = 'us-east-1'
$perfil = 'mi-perfil-lab'
foreach ($i in 1..10) {
    curl.exe -s "http://localhost:8080/api/observabilidad/operacion"
    curl.exe -s "http://localhost:8080/api/observabilidad/operacion?fallback=true"
}
aws --profile $perfil --region $region cloudwatch list-metrics --namespace $ns
```

En la consola de CloudWatch, crea un panel para el laboratorio. Agrega `lab.operacion.resultados.count` con ambas dimensiones, estadística **Sum** y período de un minuto. En otro gráfico muestra `lab.operacion.duracion.avg` con **Average** y `lab.operacion.duracion.max` con **Maximum**. Compara los gráficos durante una [ejecución JMeter](pruebas.md#jmeter-563). Si una serie recién publicada tarda en aparecer, verifica la región y espera su indexación.

## Ejercicio 3 · Alarma por recuperaciones

Crea una alarma de prueba con nombre único. Entrará en `ALARM` si registra como mínimo tres recuperaciones en un minuto. La configuración considera saludable un intervalo sin datos y permite practicar la evaluación sin acciones de notificación.

```powershell
$alarma = "spring-reactive-fallback-lab-$(Get-Random)"
aws --profile $perfil --region $region cloudwatch put-metric-alarm --alarm-name $alarma `
  --namespace $ns --metric-name lab.operacion.resultados.count `
  --dimensions Name=resultado,Value=fallback --statistic Sum --period 60 `
  --threshold 3 --comparison-operator GreaterThanOrEqualToThreshold `
  --evaluation-periods 1 --datapoints-to-alarm 1 --treat-missing-data notBreaching
foreach ($i in 1..10) {
    curl.exe -s "http://localhost:8080/api/observabilidad/operacion?fallback=true"
}
aws --profile $perfil --region $region cloudwatch describe-alarms --alarm-names $alarma
```

Repite `describe-alarms` después de la publicación y evaluación del intervalo. Al terminar, elimina la alarma de práctica, borra el panel desde la consola y detén la aplicación con el perfil `cloudwatch`. Las métricas personalizadas y los recursos de CloudWatch pueden generar cargos.

```powershell
aws --profile $perfil --region $region cloudwatch delete-alarms --alarm-names $alarma
Remove-Item Env:SPRING_PROFILES_ACTIVE
```

Código del [ejercicio de métricas](../src/main/java/com/doctools/springreactive/observabilidad/ObservabilidadController.java) y del [exportador CloudWatch](../src/main/java/com/doctools/springreactive/observabilidad/CloudWatchConfig.java).

Referencias de [Micrometer CloudWatch](https://docs.micrometer.io/micrometer/reference/implementations/cloudwatch.html), [credenciales del SDK Java](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/credentials-chain.html), [métricas personalizadas](https://docs.aws.amazon.com/AmazonCloudWatch/latest/monitoring/publishingMetrics.html), [paneles](https://docs.aws.amazon.com/AmazonCloudWatch/latest/monitoring/CloudWatch_Dashboards.html) y [alarmas](https://docs.aws.amazon.com/cli/latest/reference/cloudwatch/put-metric-alarm.html).

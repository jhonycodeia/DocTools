# Ejercicio de mensajería con SQS y Lambda

[Volver al README](../README.md) · [Despliegue AWS](aws.md) · [Pruebas](pruebas.md)

```mermaid
flowchart LR
    Cliente["Cliente REST"] --> API["WebFlux y SqsAsyncClient"]
    API -->|SendMessage| SQS["SQS Standard"]
    SQS -->|Lote de hasta diez mensajes| Lambda["Lambda Python"]
    Lambda --> Logs["CloudWatch Logs"]
    SQS -->|Cinco entregas fallidas| DLQ["Cola de mensajes fallidos"]
    DLQ --> Alarma["Alarma CloudWatch"]
```

| Componente | Ejercicio |
| --- | --- |
| [MensajeriaController](../src/main/java/com/doctools/springreactive/mensajeria/MensajeriaController.java) | Valida un evento y devuelve 202 tras la confirmación de SQS con `eventoId` y `mensajeId` |
| [PublicadorSqs](../src/main/java/com/doctools/springreactive/mensajeria/PublicadorSqs.java) | Adapta un `CompletableFuture` con `Mono.fromFuture`, espera la suscripción y transforma fallos del SDK en 503 |
| [Lambda](../terraform/lambda/procesar_eventos.py) | Valida el JSON de cada registro y responde con `batchItemFailures` solo para los mensajes inválidos |
| [SQS y DLQ](../terraform/mensajeria.tf) | Aplica hasta cinco entregas, ventana de visibilidad y retención mayor en la DLQ |

Las colas Standard ofrecen entrega al menos una vez. Una entrada duplicada puede producir otro log con el mismo `eventoId`. En este ejercicio el consumidor registra el evento. Un consumidor que modifique datos tendría que conservar ese identificador junto a su efecto para deduplicar.

## Configuración

En EKS, Terraform activa el perfil `sqs` y establece la URL de la cola. Para ejecutar Java local contra la cola de AWS, define las variables bajo una identidad con permiso `sqs:SendMessage`.

```powershell
$env:SPRING_PROFILES_ACTIVE = 'sqs'
$env:AWS_REGION = terraform -chdir=terraform output -raw region
$env:LAB_SQS_QUEUE_URL = terraform -chdir=terraform output -raw sqs_url
.\mvnw.cmd spring-boot:run
```

## Probar en AWS

Abre el puerto local del Service con el [reenvío de EKS](aws.md#3-desplegar-y-verificar-los-tres-pods).

```powershell
$region = terraform -chdir=terraform output -raw region
$base = 'http://127.0.0.1:8082'
$logsLambda = terraform -chdir=terraform output -raw lambda_logs
$cuerpo = @{ tipo = 'PRODUCTO_CREADO'; referencia = 'producto-21' } | ConvertTo-Json
$confirmacion = Invoke-RestMethod -Method Post "$base/api/mensajeria/eventos" -ContentType 'application/json' -Body $cuerpo
$confirmacion
aws logs tail $logsLambda --region $region --since 10m | Select-String $confirmacion.eventoId
```

La respuesta tendrá un identificador de evento y otro de SQS. Busca una línea con `"estado": "procesado"` y el mismo `eventoId` en **CloudWatch → Logs → Log groups → /aws/lambda/spring-reactive-lab-eventos**. Un 202 confirma la publicación. El log confirma que el consumidor procesó el evento.

Para observar la recuperación de un mensaje inválido, envíalo directamente a la **cola del laboratorio**. Este ejemplo usa una identidad operadora con permiso de envío y lectura de atributos.

```powershell
$cola = terraform -chdir=terraform output -raw sqs_url
$dlq = terraform -chdir=terraform output -raw dlq_url
$funcion = terraform -chdir=terraform output -raw lambda_nombre
aws lambda list-event-source-mappings --region $region --function-name $funcion `
    --query 'EventSourceMappings[].{estado:State,respuestas:FunctionResponseTypes}'
aws sqs send-message --region $region --queue-url $cola --message-body 'evento-invalido-de-laboratorio'
aws logs tail $logsLambda --region $region --since 10m
aws sqs get-queue-attributes --region $region --queue-url $dlq `
    --attribute-names ApproximateNumberOfMessages
```

Observa `Enabled`, `ReportBatchItemFailures`, las líneas `evento_invalido` y la llegada a la DLQ después de las entregas previstas. Debido al plazo de visibilidad de 65 segundos y a la evaluación de CloudWatch, esta parte tarda varios minutos. Después puedes inspeccionar la DLQ desde **SQS → Queues** y la alarma **spring-reactive-lab-mensajes-dlq** desde CloudWatch.

## Verificación local

JUnit usa un `SqsAsyncClient` de Mockito para probar el envío diferido y el 503. Karate verifica el contrato 202 y la validación 400 con el mismo adaptador simulado. Python prueba que una entrada inválida en el lote queda marcada para reintento y que un evento válido se procesa.

```powershell
.\mvnw.cmd '-Dtest=PublicadorSqsTest,ApiKarateTest' test
python -B -m unittest discover -s terraform/lambda -v
```

Referencias de [SQS como origen de Lambda](https://docs.aws.amazon.com/lambda/latest/dg/services-sqs-configure.html), [respuesta parcial de lotes](https://docs.aws.amazon.com/lambda/latest/dg/services-sqs-errorhandling.html) y [colas DLQ](https://docs.aws.amazon.com/AWSSimpleQueueService/latest/SQSDeveloperGuide/sqs-dead-letter-queues.html).
